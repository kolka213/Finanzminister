package de.schwabe.finanzminister.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import de.schwabe.finanzminister.booking.Booking;
import de.schwabe.finanzminister.booking.BookingStatus;
import de.schwabe.finanzminister.category.Category;
import de.schwabe.finanzminister.category.CategoryKind;
import de.schwabe.finanzminister.rule.CategorizationService.Categorizer;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Which category a booking gets decides whether it counts as income, expense or transfer in every total.
 */
class CategorizerTest {

    private static final String OWN_IBAN = "DE22100000000000000002";
    private static final String FOREIGN_IBAN = "DE44100000000000000004";

    private final Category transfers = new Category("Umbuchung & Sparen", CategoryKind.TRANSFER, "#000001");
    private final Category investments = new Category("Wertpapiere & Sparpläne", CategoryKind.TRANSFER, "#000002");
    private final Category groceries = new Category("Lebensmittel", CategoryKind.EXPENSE, "#000003");
    private final Category otherExpenses = new Category("Sonstige Ausgaben", CategoryKind.EXPENSE, "#000004");
    private final Category salary = new Category("Gehalt & Einkommen", CategoryKind.INCOME, "#000005");

    private final CategoryRule groceriesRule = this.rule(this.groceries, RuleField.COUNTERPARTY_NAME, "rewe", 80);
    private final CategoryRule salaryRule = this.rule(this.salary, RuleField.BOOKING_TEXT, "lohn", 50);
    private final CategoryRule tradeRepublicRule = this.rule(this.transfers, RuleField.COUNTERPARTY_NAME,
            "trade republic", 60);

    @Test
    void debitToOwnAccountIsTransferEvenIfARuleMatches() {
        final Booking booking = this.booking("-500.00", "REWE Markt", OWN_IBAN);
        assertEquals(Optional.of(this.transfers), this.categorizer(this.groceriesRule).categoryFor(booking));
    }

    @Test
    void creditFromOwnAccountIsTransfer() {
        final Booking booking = this.booking("200.00", "Eigenes Tagesgeld", OWN_IBAN);
        assertEquals(Optional.of(this.transfers), this.categorizer().categoryFor(booking));
    }

    @Test
    void foreignIbanIsCategorizedByRules() {
        final Booking booking = this.booking("-50.25", "REWE Markt", FOREIGN_IBAN);
        assertEquals(Optional.of(this.groceries), this.categorizer(this.groceriesRule).categoryFor(booking));
    }

    @Test
    void bookingWithoutIbanIsCategorizedByRules() {
        final Booking booking = this.booking("-50.25", "REWE Markt", null);
        assertEquals(Optional.of(this.groceries), this.categorizer(this.groceriesRule).categoryFor(booking));
    }

    @Test
    void expenseRulesOnlyMatchDebits() {
        final Booking refund = this.booking("20.00", "REWE Markt", FOREIGN_IBAN);
        assertEquals(Optional.empty(), this.categorizer(this.groceriesRule).categoryFor(refund));
    }

    @Test
    void incomeRulesOnlyMatchCredits() {
        final Booking reversal = this.booking("-3000.00", "Arbeitgeber Beispiel AG", FOREIGN_IBAN);
        reversal.setBookingText("Lohn");
        assertEquals(Optional.empty(), this.categorizer(this.salaryRule).categoryFor(reversal));

        final Booking salaryPayment = this.booking("3000.00", "Arbeitgeber Beispiel AG", FOREIGN_IBAN);
        salaryPayment.setBookingText("Lohn");
        assertEquals(Optional.of(this.salary), this.categorizer(this.salaryRule).categoryFor(salaryPayment));
    }

    @Test
    void transferRulesMatchBothDirections() {
        final Categorizer categorizer = this.categorizer(this.tradeRepublicRule);
        assertEquals(Optional.of(this.transfers),
                categorizer.categoryFor(this.booking("-100.00", "Trade Republic Bank GmbH", FOREIGN_IBAN)));
        assertEquals(Optional.of(this.transfers),
                categorizer.categoryFor(this.booking("100.00", "Trade Republic Bank GmbH", FOREIGN_IBAN)));
    }

    @Test
    void zeroAmountMatchesExpenseAndIncomeRules() {
        final Booking zero = this.booking("0.00", "REWE Markt", FOREIGN_IBAN);
        assertEquals(Optional.of(this.groceries), this.categorizer(this.groceriesRule).categoryFor(zero));
    }

    @Test
    void firstMatchingRuleInPriorityOrderWins() {
        final CategoryRule userRule = this.rule(this.otherExpenses, RuleField.COUNTERPARTY_NAME, "rewe", 10);
        final Booking booking = this.booking("-50.25", "REWE Markt", FOREIGN_IBAN);
        assertEquals(Optional.of(this.otherExpenses),
                this.categorizer(userRule, this.groceriesRule).categoryFor(booking));
        assertEquals(Optional.of(this.groceries),
                this.categorizer(this.groceriesRule, userRule).categoryFor(booking));
    }

    @Test
    void ruleOfWrongDirectionIsSkippedForTheNextMatchingOne() {
        final CategoryRule investmentRule = this.rule(this.investments, RuleField.COUNTERPARTY_NAME, "rewe", 90);
        final Booking refund = this.booking("20.00", "REWE Markt", FOREIGN_IBAN);
        assertEquals(Optional.of(this.investments),
                this.categorizer(this.groceriesRule, investmentRule).categoryFor(refund));
    }

    @Test
    void bookingWithoutMatchStaysUncategorized() {
        final Booking booking = this.booking("-1000.00", "Vermieter Beispiel", FOREIGN_IBAN);
        assertEquals(Optional.empty(), this.categorizer(this.groceriesRule, this.salaryRule).categoryFor(booking));
    }

    @Test
    void ownIbanWithoutTransferCategoryFallsBackToRules() {
        final Categorizer categorizer = new Categorizer(List.of(this.groceriesRule), Set.of(OWN_IBAN),
                Optional.empty(), new RuleMatcher());
        assertEquals(Optional.of(this.groceries),
                categorizer.categoryFor(this.booking("-50.00", "REWE Markt", OWN_IBAN)));
    }

    @Test
    void manualCategoryIsNeverChanged() {
        final Booking booking = this.booking("-500.00", "Eigenes Tagesgeld", OWN_IBAN);
        booking.assignCategoryManually(this.otherExpenses);

        assertFalse(this.categorizer().apply(booking));
        assertEquals(Optional.of(this.otherExpenses), booking.getCategory());
    }

    @Test
    void automaticCategoryIsReplacedAndRemoved() {
        final Booking booking = this.booking("-500.00", "Eigenes Tagesgeld", OWN_IBAN);
        booking.assignCategoryAutomatically(this.otherExpenses);

        this.categorizer().apply(booking);
        assertEquals(Optional.of(this.transfers), booking.getCategory());

        new Categorizer(List.of(), Set.of(), Optional.of(this.transfers), new RuleMatcher()).apply(booking);
        assertEquals(Optional.empty(), booking.getCategory());
    }

    private Categorizer categorizer(final CategoryRule... rules) {
        return new Categorizer(List.of(rules), Set.of(OWN_IBAN), Optional.of(this.transfers), new RuleMatcher());
    }

    private CategoryRule rule(final Category category, final RuleField field, final String pattern,
            final int priority) {
        return new CategoryRule(null, category, field, MatchType.REGEX, pattern, priority);
    }

    private Booking booking(final String amount, final String counterpartyName, final String counterpartyIban) {
        final Booking booking = new Booking(null, LocalDate.of(2026, 3, 1), new BigDecimal(amount),
                BookingStatus.BOOKED, "fingerprint");
        booking.setCounterpartyName(counterpartyName);
        booking.setCounterpartyIban(counterpartyIban);
        return booking;
    }
}
