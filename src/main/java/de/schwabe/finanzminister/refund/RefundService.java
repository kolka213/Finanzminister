package de.schwabe.finanzminister.refund;

import de.schwabe.finanzminister.booking.Booking;
import de.schwabe.finanzminister.booking.BookingDto;
import de.schwabe.finanzminister.booking.BookingRepository;
import de.schwabe.finanzminister.category.CategoryKind;
import de.schwabe.finanzminister.common.BadRequestMessageException;
import de.schwabe.finanzminister.common.ConflictException;
import de.schwabe.finanzminister.common.ErrorCode;
import de.schwabe.finanzminister.common.ResourceNotFoundException;
import de.schwabe.finanzminister.user.CurrentUser;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Links expenses paid in advance with the refunds that paid them back, so both net out of income and expenses.
 * The netted part of each booking is stored on the booking ({@link Booking#getNettedAmount()}), so all totals only
 * need to sum {@code amount - nettedAmount}. It is recalculated whenever a link or its bookings change.
 */
@ApplicationScoped
public class RefundService {

    static final int CANDIDATE_DAYS = 60;
    static final int MAX_CANDIDATES = 200;

    private final RefundLinkRepository refundLinkRepository;
    private final BookingRepository bookingRepository;
    private final CurrentUser currentUser;

    public RefundService(final RefundLinkRepository refundLinkRepository, final BookingRepository bookingRepository,
            final CurrentUser currentUser) {
        this.refundLinkRepository = refundLinkRepository;
        this.bookingRepository = bookingRepository;
        this.currentUser = currentUser;
    }

    public RefundLinkDto get(final long id) {
        final RefundLink link = this.findLink(id);
        return this.toDto(link, this.bookingsOf(link));
    }

    @Transactional
    public RefundLinkDto create(final SaveRefundLinkRequest request) {
        final List<Booking> bookings = this.loadBookings(request.bookingIds());
        bookings.stream()
                .filter(booking -> booking.getRefundLink().isPresent())
                .findAny()
                .ifPresent(booking -> {
                    throw new ConflictException(ErrorCode.REFUND_BOOKING_ALREADY_LINKED);
                });
        final RefundLink link = new RefundLink(this.currentUser.reference());
        this.refundLinkRepository.persist(link);
        this.apply(link, bookings);
        return this.toDto(link, bookings);
    }

    /**
     * Replaces the bookings of the link: bookings left out are unlinked, new ones are added.
     */
    @Transactional
    public RefundLinkDto update(final long id, final SaveRefundLinkRequest request) {
        final RefundLink link = this.findLink(id);
        final List<Booking> bookings = this.loadBookings(request.bookingIds());
        bookings.stream()
                .filter(booking -> booking.getRefundLink()
                        .filter(other -> !other.getId().equals(link.getId()))
                        .isPresent())
                .findAny()
                .ifPresent(booking -> {
                    throw new ConflictException(ErrorCode.REFUND_BOOKING_ALREADY_LINKED);
                });
        final Set<Long> kept = bookings.stream().map(Booking::getId).collect(Collectors.toSet());
        this.bookingsOf(link).stream()
                .filter(booking -> !kept.contains(booking.getId()))
                .forEach(Booking::unlinkRefund);
        this.apply(link, bookings);
        return this.toDto(link, bookings);
    }

    @Transactional
    public void delete(final long id) {
        final RefundLink link = this.findLink(id);
        this.bookingsOf(link).forEach(Booking::unlinkRefund);
        this.refundLinkRepository.delete(link);
    }

    /**
     * Unlinked bookings within {@value #CANDIDATE_DAYS} days of the booking, without transfers. The suggested
     * combination comes first, then bookings on the other side, each by distance in time.
     */
    public RefundCandidates candidates(final long bookingId) {
        final long userId = this.currentUser.id();
        final Booking booking = this.bookingRepository.findByIdAndUser(bookingId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND));
        final LocalDate date = booking.getBookingDate();
        final List<Booking> others = this.bookingRepository.getEntityManager().createQuery("""
                        select b from Booking b join fetch b.account left join fetch b.category c
                        where b.account.user.id = :userId and b.id <> :id and b.refundLink is null
                            and b.amount <> 0 and b.bookingDate between :from and :to
                            and (c is null or c.kind <> :transfer)
                        """, Booking.class)
                .setParameter("userId", userId)
                .setParameter("id", bookingId)
                .setParameter("from", date.minusDays(CANDIDATE_DAYS))
                .setParameter("to", date.plusDays(CANDIDATE_DAYS))
                .setParameter("transfer", CategoryKind.TRANSFER)
                .getResultList();
        final List<Long> suggested = RefundMatcher.suggest(RefundItem.from(booking),
                others.stream().map(RefundItem::from).toList());
        final Set<Long> suggestedSet = new HashSet<>(suggested);
        final Comparator<Booking> order = Comparator
                .comparing((Booking candidate) -> !suggestedSet.contains(candidate.getId()))
                .thenComparing(candidate -> candidate.getAmount().signum() == booking.getAmount().signum())
                .thenComparingLong(candidate -> Math.abs(ChronoUnit.DAYS.between(date, candidate.getBookingDate())))
                .thenComparing(Booking::getId);
        return new RefundCandidates(others.stream()
                .sorted(order)
                .limit(MAX_CANDIDATES)
                .map(BookingDto::from)
                .toList(), suggested);
    }

    /**
     * Recalculates all links of the user after bookings changed outside of a link, e.g. when an import replaced
     * pending bookings or an account was deleted. Links that lost one side are removed.
     */
    @Transactional
    public void recalculate(final long userId) {
        this.bookingRepository.flush();
        final Map<RefundLink, List<Booking>> byLink = this.bookingRepository.getEntityManager().createQuery(
                        "select b from Booking b join fetch b.refundLink l where l.user.id = :userId", Booking.class)
                .setParameter("userId", userId)
                .getResultStream()
                .collect(Collectors.groupingBy(booking -> booking.getRefundLink().orElseThrow()));
        byLink.forEach((link, bookings) -> {
            if (RefundService.hasBothSides(bookings)) {
                this.apply(link, bookings);
            } else {
                bookings.forEach(Booking::unlinkRefund);
                this.refundLinkRepository.delete(link);
            }
        });
        this.bookingRepository.flush();
        this.refundLinkRepository.deleteEmpty(userId);
    }

    private void apply(final RefundLink link, final List<Booking> bookings) {
        final Map<Long, BigDecimal> netted = RefundNetting.net(bookings.stream().map(RefundItem::from).toList());
        bookings.forEach(booking -> booking.linkRefund(link, netted.get(booking.getId())));
    }

    private List<Booking> loadBookings(final List<Long> ids) {
        final long userId = this.currentUser.id();
        final List<Booking> bookings = new LinkedHashSet<>(ids).stream()
                .map(id -> this.bookingRepository.findByIdAndUser(id, userId)
                        .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND)))
                .toList();
        // A transfer never counts as income or expense, so netting it would remove its counterpart one-sided.
        bookings.stream()
                .filter(booking -> booking.getCategory()
                        .filter(category -> category.getKind() == CategoryKind.TRANSFER)
                        .isPresent())
                .findAny()
                .ifPresent(booking -> {
                    throw new BadRequestMessageException(ErrorCode.REFUND_LINK_TRANSFER);
                });
        return Optional.of(bookings)
                .filter(RefundService::hasBothSides)
                .orElseThrow(() -> new BadRequestMessageException(ErrorCode.REFUND_LINK_NEEDS_BOTH_SIDES));
    }

    private static boolean hasBothSides(final List<Booking> bookings) {
        return bookings.stream().anyMatch(booking -> booking.getAmount().signum() < 0)
                && bookings.stream().anyMatch(booking -> booking.getAmount().signum() > 0);
    }

    private RefundLink findLink(final long id) {
        return this.refundLinkRepository.findByIdAndUser(id, this.currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.REFUND_LINK_NOT_FOUND));
    }

    private List<Booking> bookingsOf(final RefundLink link) {
        return this.bookingRepository.getEntityManager().createQuery("""
                        select b from Booking b join fetch b.account left join fetch b.category
                        where b.refundLink = :link
                        """, Booking.class)
                .setParameter("link", link)
                .getResultList();
    }

    private RefundLinkDto toDto(final RefundLink link, final List<Booking> bookings) {
        final List<RefundItem> items = bookings.stream().map(RefundItem::from).toList();
        final BigDecimal expenses = RefundNetting.sideTotal(items, RefundItem::isDebit);
        final BigDecimal refunds = RefundNetting.sideTotal(items, RefundItem::isCredit);
        return new RefundLinkDto(link.getId(), bookings.stream()
                .sorted(Comparator.comparing(Booking::getBookingDate).thenComparing(Booking::getId))
                .map(BookingDto::from)
                .toList(), expenses, refunds, expenses.min(refunds), refunds.subtract(expenses));
    }
}
