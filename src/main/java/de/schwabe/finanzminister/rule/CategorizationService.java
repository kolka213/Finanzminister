package de.schwabe.finanzminister.rule;

import de.schwabe.finanzminister.account.Account;
import de.schwabe.finanzminister.account.AccountRepository;
import de.schwabe.finanzminister.booking.Booking;
import de.schwabe.finanzminister.booking.BookingRepository;
import de.schwabe.finanzminister.category.Category;
import de.schwabe.finanzminister.category.CategoryRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Assigns a category to bookings automatically.
 * Transfers between own accounts are always detected as internal transfers,
 * after that the first matching rule applies. Manually set categories stay unchanged.
 */
@ApplicationScoped
public class CategorizationService {

    static final String TRANSFER_CATEGORY = "Umbuchung & Sparen";

    private final CategoryRuleRepository ruleRepository;
    private final CategoryRepository categoryRepository;
    private final AccountRepository accountRepository;
    private final BookingRepository bookingRepository;

    public CategorizationService(final CategoryRuleRepository ruleRepository,
            final CategoryRepository categoryRepository, final AccountRepository accountRepository,
            final BookingRepository bookingRepository) {
        this.ruleRepository = ruleRepository;
        this.categoryRepository = categoryRepository;
        this.accountRepository = accountRepository;
        this.bookingRepository = bookingRepository;
    }

    /**
     * Creates a categorizer with the user's rules, the default rules and the user's own accounts.
     */
    public Categorizer newCategorizer(final long userId) {
        final Set<String> ownIbans = this.accountRepository.listByUser(userId).stream()
                .map(Account::getIban)
                .flatMap(Optional::stream)
                .collect(Collectors.toSet());
        return new Categorizer(this.ruleRepository.listForUser(userId), ownIbans,
                this.categoryRepository.findByName(TRANSFER_CATEGORY), new RuleMatcher());
    }

    /**
     * Recategorizes all bookings of the user that were not assigned manually.
     *
     * @return number of bookings whose category changed
     */
    @Transactional
    public int recategorizeAll(final long userId) {
        final Categorizer categorizer = this.newCategorizer(userId);
        return (int) this.bookingRepository.stream("categoryManual = false and account.user.id = ?1", userId)
                .filter(categorizer::apply)
                .count();
    }

    public static final class Categorizer {

        private final List<CategoryRule> rules;
        private final Set<String> ownIbans;
        private final Optional<Category> transferCategory;
        private final RuleMatcher matcher;

        Categorizer(final List<CategoryRule> rules, final Set<String> ownIbans,
                final Optional<Category> transferCategory, final RuleMatcher matcher) {
            this.rules = rules;
            this.ownIbans = ownIbans;
            this.transferCategory = transferCategory;
            this.matcher = matcher;
        }

        public Optional<Category> categoryFor(final Booking booking) {
            return booking.getCounterpartyIban()
                    .filter(this.ownIbans::contains)
                    .flatMap(iban -> this.transferCategory)
                    .or(() -> this.matcher.firstMatch(this.rulesFittingDirection(booking), booking)
                            .map(CategoryRule::getCategory));
        }

        /**
         * Expense categories only match debits, income categories only match credits.
         */
        private List<CategoryRule> rulesFittingDirection(final Booking booking) {
            final int sign = booking.getAmount().signum();
            return this.rules.stream()
                    .filter(rule -> switch (rule.getCategory().getKind()) {
                        case EXPENSE -> sign <= 0;
                        case INCOME -> sign >= 0;
                        case TRANSFER -> true;
                    })
                    .toList();
        }

        /**
         * Sets the matching category unless the booking was categorized manually.
         *
         * @return {@code true} if the category changed
         */
        public boolean apply(final Booking booking) {
            if (booking.isCategoryManual()) {
                return false;
            }
            final Optional<Long> before = booking.getCategory().map(Category::getId);
            final Optional<Category> category = this.categoryFor(booking);
            booking.assignCategoryAutomatically(category.orElse(null));
            return !before.equals(category.map(Category::getId));
        }
    }
}
