package de.finanzminister.rule;

import de.finanzminister.account.Account;
import de.finanzminister.account.AccountRepository;
import de.finanzminister.booking.Booking;
import de.finanzminister.booking.BookingRepository;
import de.finanzminister.category.Category;
import de.finanzminister.category.CategoryRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Ordnet Umsätzen automatisch eine Kategorie zu.
 * Überweisungen zwischen eigenen Konten werden immer als Umbuchung erkannt,
 * danach gilt die erste passende Regel. Manuell gesetzte Kategorien bleiben unverändert.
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
     * Erstellt einen Kategorisierer mit dem aktuellen Stand der Regeln und eigenen Konten.
     */
    public Categorizer newCategorizer() {
        final Set<String> ownIbans = this.accountRepository.listAll().stream()
                .map(Account::getIban)
                .flatMap(Optional::stream)
                .collect(Collectors.toSet());
        return new Categorizer(this.ruleRepository.listByPriority(), ownIbans,
                this.categoryRepository.findByName(TRANSFER_CATEGORY), new RuleMatcher());
    }

    /**
     * Kategorisiert alle nicht manuell zugeordneten Umsätze neu.
     *
     * @return Anzahl der Umsätze, deren Kategorie sich geändert hat
     */
    @Transactional
    public int recategorizeAll() {
        final Categorizer categorizer = this.newCategorizer();
        return (int) this.bookingRepository.stream("categoryManual = false")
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
         * Ausgabenkategorien passen nur zu Abbuchungen, Einnahmekategorien nur zu Gutschriften.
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
         * Setzt die passende Kategorie, sofern der Umsatz nicht manuell kategorisiert wurde.
         *
         * @return {@code true}, wenn sich die Kategorie geändert hat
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
