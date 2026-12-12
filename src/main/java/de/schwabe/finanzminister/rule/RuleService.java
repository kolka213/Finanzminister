package de.schwabe.finanzminister.rule;

import de.schwabe.finanzminister.booking.Booking;
import de.schwabe.finanzminister.booking.BookingRepository;
import de.schwabe.finanzminister.category.Category;
import de.schwabe.finanzminister.category.CategoryKind;
import de.schwabe.finanzminister.category.CategoryRepository;
import de.schwabe.finanzminister.common.BadRequestMessageException;
import de.schwabe.finanzminister.common.ErrorCode;
import de.schwabe.finanzminister.common.ForbiddenActionException;
import de.schwabe.finanzminister.common.ResourceNotFoundException;
import de.schwabe.finanzminister.user.CurrentUser;
import de.schwabe.finanzminister.user.User;
import de.schwabe.finanzminister.user.UserRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

@ApplicationScoped
public class RuleService {

    /** User rules take precedence over the default rules. */
    static final int USER_RULE_PRIORITY = 10;

    private final CategoryRuleRepository ruleRepository;
    private final CategorizationService categorizationService;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final CategoryRepository categoryRepository;
    private final CurrentUser currentUser;

    public RuleService(final CategoryRuleRepository ruleRepository,
            final CategorizationService categorizationService, final UserRepository userRepository,
            final BookingRepository bookingRepository, final CategoryRepository categoryRepository,
            final CurrentUser currentUser) {
        this.ruleRepository = ruleRepository;
        this.categorizationService = categorizationService;
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
        this.categoryRepository = categoryRepository;
        this.currentUser = currentUser;
    }

    public List<RuleDto> listAll() {
        return this.ruleRepository.listForUser(this.currentUser.id()).stream().map(RuleDto::from).toList();
    }

    /**
     * Derives a rule from one of the user's transactions and counts the user's transactions it would match,
     * without saving anything.
     */
    @Transactional
    public RuleProposal propose(final long bookingId) {
        return this.proposal(this.suggestionFor(this.booking(bookingId)));
    }

    /**
     * Counts the user's transactions that a rule with the given field, match type and pattern would match,
     * without saving anything.
     */
    @Transactional
    public RuleProposal proposePattern(final RuleField field, final MatchType matchType, final String pattern) {
        return this.proposal(RuleService.checked(field, matchType, pattern));
    }

    /**
     * Creates a user rule derived from one of the user's transactions (or changes the category of an identical
     * rule) and recategorizes the user's transactions that were not categorized by hand.
     */
    @Transactional
    public CreatedRule createFromBooking(final long bookingId, final long categoryId) {
        return this.create(this.suggestionFor(this.booking(bookingId)), categoryId);
    }

    /**
     * Creates a user rule with the given field, match type and pattern (or changes the category of an identical
     * rule) and recategorizes the user's transactions that were not categorized by hand.
     */
    @Transactional
    public CreatedRule createFromPattern(final RuleField field, final MatchType matchType, final String pattern,
            final long categoryId) {
        return this.create(RuleService.checked(field, matchType, pattern), categoryId);
    }

    private RuleProposal proposal(final RuleSuggestion suggestion) {
        final CategoryRule probe = this.probe(suggestion);
        final RuleMatcher matcher = new RuleMatcher();
        final long matching = this.bookingRepository.stream("account.user.id = ?1", this.currentUser.id())
                .filter(booking -> matcher.matches(probe, booking))
                .count();
        return new RuleProposal(suggestion.field(), suggestion.matchType(), suggestion.pattern(), matching);
    }

    private CreatedRule create(final RuleSuggestion suggestion, final long categoryId) {
        final Category category = this.categoryRepository.findByIdOptional(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.CATEGORY_NOT_FOUND));
        if (category.getKind() == CategoryKind.TRANSFER && this.matchesRefundLinked(suggestion)) {
            throw new BadRequestMessageException(ErrorCode.RULE_TRANSFER_REFUND_LINKED);
        }
        final Optional<String> previousCategory = this.ruleRepository
                .findSame(this.currentUser.id(), suggestion.field(), suggestion.matchType(), suggestion.pattern())
                .map(existing -> existing.getCategory().getName());
        final CategoryRule rule = this.upsert(suggestion, category);
        this.ruleRepository.flush();
        final int recategorized = this.categorizationService.recategorizeAll(this.currentUser.id());
        return new CreatedRule(RuleDto.from(rule), previousCategory.orElse(null), recategorized);
    }

    /**
     * A user-given pattern must not be blank, and a regular expression must compile: the matcher silently
     * ignores invalid ones, so such a rule would never match.
     */
    private static RuleSuggestion checked(final RuleField field, final MatchType matchType, final String pattern) {
        return Optional.ofNullable(pattern)
                .map(String::strip)
                .filter(text -> !text.isEmpty())
                .filter(text -> matchType != MatchType.REGEX || RuleService.compiles(text))
                .map(text -> new RuleSuggestion(field, matchType, text))
                .orElseThrow(() -> new BadRequestMessageException(ErrorCode.INVALID_RULE_PATTERN));
    }

    private static boolean compiles(final String regex) {
        try {
            Pattern.compile(regex);
            return true;
        } catch (final PatternSyntaxException e) {
            return false;
        }
    }

    /**
     * A transfer rule must not reach refund-linked bookings: transfers never count, so the link would net out
     * only its other side.
     */
    private boolean matchesRefundLinked(final RuleSuggestion suggestion) {
        final CategoryRule probe = this.probe(suggestion);
        final RuleMatcher matcher = new RuleMatcher();
        return this.bookingRepository
                .stream("categoryManual = false and account.user.id = ?1", this.currentUser.id())
                .filter(booking -> booking.getRefundLink().isPresent())
                .anyMatch(booking -> matcher.matches(probe, booking));
    }

    /**
     * Unsaved rule used only for matching: the matcher reads field, match type and pattern.
     */
    private CategoryRule probe(final RuleSuggestion suggestion) {
        return new CategoryRule(this.currentUser.reference(), null, suggestion.field(), suggestion.matchType(),
                suggestion.pattern(), USER_RULE_PRIORITY);
    }

    private Booking booking(final long bookingId) {
        return this.bookingRepository.findByIdAndUser(bookingId, this.currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BOOKING_NOT_FOUND));
    }

    private RuleSuggestion suggestionFor(final Booking booking) {
        return RuleSuggestion.forBooking(booking)
                .orElseThrow(() -> new BadRequestMessageException(ErrorCode.NO_RULE_DERIVABLE));
    }

    /**
     * Creates a user rule or changes the category of an identical existing rule.
     */
    @Transactional
    public CategoryRule upsert(final RuleSuggestion suggestion, final Category category) {
        final CategoryRule rule = this.ruleRepository
                .findSame(this.currentUser.id(), suggestion.field(), suggestion.matchType(), suggestion.pattern())
                .orElseGet(() -> new CategoryRule(this.currentUser.reference(), category, suggestion.field(), suggestion.matchType(),
                        suggestion.pattern(), USER_RULE_PRIORITY));
        rule.setCategory(category);
        this.ruleRepository.persist(rule);
        return rule;
    }

    /**
     * Deletes one of the user's rules and recategorizes their bookings. Default rules apply to all users,
     * so only an admin can delete them, and then the bookings of all users are recategorized.
     */
    @Transactional
    public void delete(final long id) {
        final CategoryRule rule = this.ruleRepository.findVisible(id, this.currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.RULE_NOT_FOUND));
        final boolean defaultRule = rule.getUser().isEmpty();
        if (defaultRule && !this.currentUser.isAdmin()) {
            throw new ForbiddenActionException(ErrorCode.RULE_DEFAULT_READ_ONLY);
        }
        this.ruleRepository.delete(rule);
        this.ruleRepository.flush();
        final List<Long> affectedUsers = defaultRule
                ? this.userRepository.listAll().stream().map(User::getId).toList()
                : List.of(this.currentUser.id());
        affectedUsers.forEach(this.categorizationService::recategorizeAll);
    }
}
