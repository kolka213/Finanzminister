package de.schwabe.finanzminister.booking;

import de.schwabe.finanzminister.category.Category;
import de.schwabe.finanzminister.category.CategoryKind;
import de.schwabe.finanzminister.category.CategoryRepository;
import de.schwabe.finanzminister.common.BadRequestMessageException;
import de.schwabe.finanzminister.common.ErrorCode;
import de.schwabe.finanzminister.common.ResourceNotFoundException;
import de.schwabe.finanzminister.rule.CategorizationService;
import de.schwabe.finanzminister.rule.CategoryRule;
import de.schwabe.finanzminister.rule.RuleDto;
import de.schwabe.finanzminister.rule.RuleService;
import de.schwabe.finanzminister.rule.RuleSuggestion;
import de.schwabe.finanzminister.user.CurrentUser;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class BookingService {

    private static final int MAX_PAGE_SIZE = 500;
    private static final String NOT_TRANSFER = "(c is null or c.kind <> :transfer)";
    /**
     * The part of a booking that counts as income or expense: refund links net out their offset part.
     */
    private static final String COUNTED_AMOUNT = "(b.amount - b.nettedAmount)";

    private final BookingRepository bookingRepository;
    private final CategoryRepository categoryRepository;
    private final RuleService ruleService;
    private final CategorizationService categorizationService;
    private final CurrentUser currentUser;

    public BookingService(final BookingRepository bookingRepository, final CategoryRepository categoryRepository,
            final RuleService ruleService, final CategorizationService categorizationService,
            final CurrentUser currentUser) {
        this.bookingRepository = bookingRepository;
        this.categoryRepository = categoryRepository;
        this.ruleService = ruleService;
        this.categorizationService = categorizationService;
        this.currentUser = currentUser;
    }

    public BookingPage search(final BookingFilter filter, final int page, final int size) {
        final int pageSize = Math.clamp(size, 1, MAX_PAGE_SIZE);
        final int pageIndex = Math.max(page, 0);
        final Where where = Where.of(this.currentUser.id(), filter);
        final EntityManager em = this.bookingRepository.getEntityManager();

        final TypedQuery<Booking> query = em.createQuery(
                "select b from Booking b join fetch b.account left join fetch b.category"
                        + where.clause() + " order by b.bookingDate desc, b.id desc",
                Booking.class);
        where.params().forEach(query::setParameter);
        final List<BookingDto> items = query
                .setFirstResult(pageIndex * pageSize)
                .setMaxResults(pageSize)
                .getResultList().stream()
                .map(BookingDto::from)
                .toList();

        final String counted = this.countsAsCashflow(filter);
        final TypedQuery<Tuple> totals = em.createQuery(
                "select count(b), "
                        + "coalesce(sum(case when b.amount > 0 and " + counted + " then " + COUNTED_AMOUNT
                        + " else 0 end), 0), "
                        + "coalesce(sum(case when b.amount < 0 and " + counted + " then " + COUNTED_AMOUNT
                        + " else 0 end), 0) "
                        + "from Booking b left join b.category c" + where.clause(),
                Tuple.class);
        where.params().forEach(totals::setParameter);
        Optional.of(counted)
                .filter(NOT_TRANSFER::equals)
                .ifPresent(condition -> totals.setParameter("transfer", CategoryKind.TRANSFER));
        final Tuple result = totals.getSingleResult();

        return new BookingPage(items, result.get(0, Long.class), pageIndex, pageSize,
                result.get(1, BigDecimal.class), result.get(2, BigDecimal.class));
    }

    /**
     * Income and expense totals leave out transfers between own accounts and securities trades, like the
     * dashboard does; otherwise every transfer would count once as expense and once as income. Expenses and
     * refunds linked to each other only count with their remainder. Only an explicit
     * category filter sums up exactly the selected category, so transfer categories still show their volume.
     */
    private String countsAsCashflow(final BookingFilter filter) {
        return filter.categoryId()
                .filter(id -> !filter.uncategorized())
                .map(id -> "1 = 1")
                .orElse(NOT_TRANSFER);
    }

    @Transactional
    public AssignCategoryResult assignCategory(final long bookingId, final AssignCategoryRequest request) {
        final Booking booking = this.bookingRepository.findByIdAndUser(bookingId, this.currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND));
        final Optional<Category> category = Optional.ofNullable(request.categoryId())
                .map(id -> this.categoryRepository.findByIdOptional(id)
                        .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.CATEGORY_NOT_FOUND)));
        booking.assignCategoryManually(category.orElse(null));

        final Optional<CategoryRule> rule = category
                .filter(selected -> request.createRule())
                .flatMap(selected -> RuleSuggestion.forBooking(booking)
                        .map(suggestion -> this.ruleService.upsert(suggestion, selected)));
        final int recategorized = rule
                .map(created -> {
                    this.bookingRepository.flush();
                    return this.categorizationService.recategorizeAll(this.currentUser.id());
                })
                .orElse(0);
        return new AssignCategoryResult(BookingDto.from(booking), rule.map(RuleDto::from).orElse(null),
                recategorized);
    }

    /**
     * Sets the same category by hand on several bookings, like the UI does without a rule. All or nothing: an
     * unknown or foreign id changes nothing. A refund-linked booking cannot become a transfer, because transfers
     * never count and the link would net out its other side alone.
     *
     * @param categoryId empty removes the category
     */
    @Transactional
    public AssignCategoriesResult assignCategories(final List<Long> bookingIds, final Optional<Long> categoryId) {
        final long userId = this.currentUser.id();
        final List<Booking> bookings = bookingIds.stream()
                .distinct()
                .map(id -> this.bookingRepository.findByIdAndUser(id, userId)
                        .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_ID_NOT_FOUND,
                                Map.of("id", String.valueOf(id)))))
                .toList();
        final Optional<Category> category = categoryId
                .map(id -> this.categoryRepository.findByIdOptional(id)
                        .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.CATEGORY_NOT_FOUND)));
        category.filter(selected -> selected.getKind() == CategoryKind.TRANSFER)
                .flatMap(transfer -> bookings.stream()
                        .filter(booking -> booking.getRefundLink().isPresent())
                        .findAny())
                .ifPresent(linked -> {
                    throw new BadRequestMessageException(ErrorCode.REFUND_LINK_TRANSFER);
                });
        bookings.forEach(booking -> booking.assignCategoryManually(category.orElse(null)));
        return new AssignCategoriesResult(bookings.size(), bookings.stream().map(BookingDto::from).toList());
    }

    /**
     * Builds the WHERE clause and its parameters from the filter, always restricted to the user's accounts.
     */
    private record Where(String clause, Map<String, Object> params) {

        static Where of(final long userId, final BookingFilter filter) {
            final List<String> conditions = new ArrayList<>();
            final Map<String, Object> params = new HashMap<>();
            conditions.add("b.account.user.id = :userId");
            params.put("userId", userId);
            filter.accountId().ifPresent(id -> {
                conditions.add("b.account.id = :accountId");
                params.put("accountId", id);
            });
            filter.contractId().ifPresent(id -> {
                conditions.add("b.contract.id = :contractId");
                params.put("contractId", id);
            });
            if (filter.uncategorized()) {
                conditions.add("b.category is null");
            } else {
                filter.categoryId().ifPresent(id -> {
                    conditions.add("b.category.id = :categoryId");
                    params.put("categoryId", id);
                });
            }
            filter.from().ifPresent(from -> {
                conditions.add("b.bookingDate >= :from");
                params.put("from", from);
            });
            filter.to().ifPresent(to -> {
                conditions.add("b.bookingDate <= :to");
                params.put("to", to);
            });
            filter.search()
                    .map(String::strip)
                    .filter(text -> !text.isEmpty())
                    .ifPresent(text -> {
                        conditions.add("(lower(b.counterpartyName) like :search or lower(b.purpose) like :search)");
                        params.put("search", "%" + text.toLowerCase(Locale.ROOT) + "%");
                    });
            final String clause = " where " + String.join(" and ", conditions);
            return new Where(clause, params);
        }
    }
}
