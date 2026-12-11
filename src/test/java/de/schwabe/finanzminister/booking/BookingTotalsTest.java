package de.schwabe.finanzminister.booking;

import static de.schwabe.finanzminister.testsupport.Amounts.assertAmount;
import static org.junit.jupiter.api.Assertions.assertEquals;

import de.schwabe.finanzminister.testsupport.SparkasseCsv;
import de.schwabe.finanzminister.testsupport.TestUser;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.path.json.JsonPath;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Income, expenses and count of the booking list ("Umsätze") for every filter combination. Each test uses a
 * user of its own, so the totals are exact.
 */
@QuarkusTest
class BookingTotalsTest {

    private static final String GIRO = "DE11100000000000000001";
    private static final String SAVINGS = "DE22100000000000000002";
    private static final String EMPLOYER = "DE33100000000000000003";
    private static final String LANDLORD = "DE44100000000000000004";
    private static final String TRADE_REPUBLIC = "DE55100000000000000005";
    private static final String SHOP = "DE66100000000000000006";
    private static final String BANK = "DE77100000000000000007";

    @Test
    void allAccountsLeaveOutTransfersBetweenOwnAccounts() {
        final Setup setup = this.giroAndSavings();

        final JsonPath all = setup.user().bookings(Map.of());
        assertEquals(9, all.getInt("totalCount"));
        assertAmount("3001.23", all, "income");
        assertAmount("-1050.25", all, "expenses");
    }

    @Test
    void accountFilterLeavesOutTransfersToo() {
        final Setup setup = this.giroAndSavings();

        final JsonPath giro = setup.user().bookings(Map.of("accountId", setup.giro()));
        assertEquals(6, giro.getInt("totalCount"));
        assertAmount("3000.00", giro, "income");
        assertAmount("-1050.25", giro, "expenses");

        final JsonPath savings = setup.user().bookings(Map.of("accountId", setup.savings()));
        assertEquals(3, savings.getInt("totalCount"));
        assertAmount("1.23", savings, "income");
        assertAmount("0", savings, "expenses");
    }

    @Test
    void transferCategoryFilterSumsTheTransfers() {
        final Setup setup = this.giroAndSavings();

        final JsonPath transfers = setup.user().bookings(Map.of("categoryId", setup.user().categoryId("TRANSFERS")));
        assertEquals(5, transfers.getInt("totalCount"));
        assertAmount("700.00", transfers, "income");
        assertAmount("-800.00", transfers, "expenses");
    }

    @Test
    void expenseAndIncomeCategoryFiltersSumThatCategory() {
        final Setup setup = this.giroAndSavings();

        final JsonPath groceries = setup.user().bookings(Map.of("categoryId", setup.user().categoryId("GROCERIES")));
        assertEquals(1, groceries.getInt("totalCount"));
        assertAmount("0", groceries, "income");
        assertAmount("-50.25", groceries, "expenses");

        final JsonPath salary = setup.user().bookings(Map.of("categoryId", setup.user().categoryId("SALARY")));
        assertEquals(1, salary.getInt("totalCount"));
        assertAmount("3000.00", salary, "income");
        assertAmount("0", salary, "expenses");
    }

    @Test
    void uncategorizedFilterSumsBookingsWithoutCategory() {
        final Setup setup = this.giroAndSavings();

        final JsonPath uncategorized = setup.user().bookings(Map.of("uncategorized", true));
        assertEquals(2, uncategorized.getInt("totalCount"));
        assertAmount("1.23", uncategorized, "income");
        assertAmount("-1000.00", uncategorized, "expenses");
    }

    @Test
    void refundInExpenseCategoryCountsAsIncome() {
        final Setup setup = this.giroAndSavings();
        setup.user().importCsv(setup.giro(), new SparkasseCsv(GIRO)
                .booked("2026-03-20", "REWE Markt Rueckgabe", SHOP, "5,25"));
        setup.user().assignCategory(setup.user().bookingId(setup.giro(), "Rueckgabe"),
                setup.user().categoryId("GROCERIES"));

        final JsonPath groceries = setup.user().bookings(Map.of("categoryId", setup.user().categoryId("GROCERIES")));
        assertEquals(2, groceries.getInt("totalCount"));
        assertAmount("5.25", groceries, "income");
        assertAmount("-50.25", groceries, "expenses");
    }

    @Test
    void periodFilterUsesBookingDateAndIncludesBothBoundaries() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-02-28", "Vor dem Monat", SHOP, "-10,00")
                .booked("2026-03-01", "Monatsanfang", SHOP, "-20,00")
                // Value date in the next month: the booking date decides.
                .booked("2026-03-31", "2026-04-01", "KARTENZAHLUNG", "Monatsende", SHOP, "-30,00")
                // Value date in the month: still outside, because it was booked in April.
                .booked("2026-04-01", "2026-03-31", "KARTENZAHLUNG", "Nach dem Monat", SHOP, "-40,00"));

        final JsonPath march = user.bookings(Map.of("from", "2026-03-01", "to", "2026-03-31"));
        assertEquals(2, march.getInt("totalCount"));
        assertAmount("-50.00", march, "expenses");

        final JsonPath fromOnly = user.bookings(Map.of("from", "2026-03-31"));
        assertEquals(2, fromOnly.getInt("totalCount"));
        assertAmount("-70.00", fromOnly, "expenses");

        final JsonPath toOnly = user.bookings(Map.of("to", "2026-03-01"));
        assertEquals(2, toOnly.getInt("totalCount"));
        assertAmount("-30.00", toOnly, "expenses");
    }

    @Test
    void combinedFiltersAllApplyToTheTotals() {
        final Setup setup = this.giroAndSavings();

        final JsonPath result = setup.user().bookings(Map.of("accountId", setup.giro(), "from", "2026-03-02",
                "to", "2026-03-31", "search", "vermieter"));
        assertEquals(1, result.getInt("totalCount"));
        assertAmount("0", result, "income");
        assertAmount("-1000.00", result, "expenses");
    }

    @Test
    void searchMatchesNameAndPurposeIgnoringCase() {
        final Setup setup = this.giroAndSavings();

        final JsonPath byName = setup.user().bookings(Map.of("search", "  rewe  "));
        assertEquals(1, byName.getInt("totalCount"));
        assertAmount("-50.25", byName, "expenses");

        // The synthetic purpose is "Test <name>", so this matches all bookings, transfers left out of the sums.
        final JsonPath byPurpose = setup.user().bookings(Map.of("search", "TEST"));
        assertEquals(9, byPurpose.getInt("totalCount"));
        assertAmount("3001.23", byPurpose, "income");
    }

    @Test
    void totalsCoverAllPagesNotOnlyTheCurrentOne() {
        final Setup setup = this.giroAndSavings();

        final JsonPath page = setup.user().bookings(Map.of("page", 2, "size", 2));
        assertEquals(2, page.getList("items").size());
        assertEquals(9, page.getInt("totalCount"));
        assertAmount("3001.23", page, "income");
        assertAmount("-1050.25", page, "expenses");

        final JsonPath beyond = setup.user().bookings(Map.of("page", 99, "size", 50));
        assertEquals(List.of(), beyond.getList("items"));
        assertEquals(9, beyond.getInt("totalCount"));
    }

    @Test
    void zeroAmountsCountButDoNotChangeTheSums() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-03-01", "Nullbuchung", SHOP, "0,00")
                .booked("2026-03-02", "Einkauf", SHOP, "-0,01")
                .booked("2026-03-03", "Gutschrift", SHOP, "0,01"));

        final JsonPath all = user.bookings(Map.of());
        assertEquals(3, all.getInt("totalCount"));
        assertAmount("0.01", all, "income");
        assertAmount("-0.01", all, "expenses");
    }

    @Test
    void emptyResultHasZeroTotals() {
        final TestUser user = TestUser.create();

        final JsonPath none = user.bookings(Map.of());
        assertEquals(0, none.getInt("totalCount"));
        assertAmount("0", none, "income");
        assertAmount("0", none, "expenses");
    }

    @Test
    void reimportsAndPendingBookingsNeverCountTwice() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        final SparkasseCsv firstExport = new SparkasseCsv(GIRO)
                .booked("2026-03-01", "Laden Eins", SHOP, "-10,00")
                .pending("2026-03-02", "Laden Zwei", SHOP, "-20,00");

        user.importCsv(giro, firstExport);
        this.assertExpenses(user, 2, "-30.00");

        // The same file again: nothing new, the pending booking is replaced by itself.
        user.importCsv(giro, firstExport);
        this.assertExpenses(user, 2, "-30.00");

        // The pending booking is now booked.
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-03-01", "Laden Eins", SHOP, "-10,00")
                .booked("2026-03-02", "Laden Zwei", SHOP, "-20,00"));
        this.assertExpenses(user, 2, "-30.00");
        assertEquals(0, user.bookings(Map.of("size", 100)).getList("items.findAll { it.status == 'PENDING' }").size());

        // Two identical bookings in one file are two payments, also after a re-import.
        final SparkasseCsv twice = new SparkasseCsv(GIRO)
                .booked("2026-03-03", "Automat", SHOP, "-5,00")
                .booked("2026-03-03", "Automat", SHOP, "-5,00");
        user.importCsv(giro, twice);
        user.importCsv(giro, twice);
        this.assertExpenses(user, 4, "-40.00");
    }

    @Test
    void pendingBookingsCountInTheTotals() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-03-01", "Laden Eins", SHOP, "-10,00")
                .pending("2026-03-02", "Laden Zwei", SHOP, "-20,00"));

        this.assertExpenses(user, 2, "-30.00");
    }

    @Test
    void paymentToAccountAddedLaterBecomesTransferAndBackWhenItIsDeleted() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-03-01", "Eigenes Tagesgeld", SAVINGS, "-500,00")
                .booked("2026-03-02", "Eigenes Tagesgeld", SAVINGS, "200,00"));

        final JsonPath before = user.bookings(Map.of());
        assertAmount("200.00", before, "income");
        assertAmount("-500.00", before, "expenses");

        // Typed with spaces and in lower case, as in the UI.
        final int savings = user.createAccount("Tagesgeld", "de22 1000 0000 0000 0000 02");
        final JsonPath withSavings = user.bookings(Map.of());
        assertAmount("0", withSavings, "income");
        assertAmount("0", withSavings, "expenses");

        user.deleteAccount(savings);
        final JsonPath afterDelete = user.bookings(Map.of());
        assertAmount("200.00", afterDelete, "income");
        assertAmount("-500.00", afterDelete, "expenses");
    }

    @Test
    void manualCategoryWinsOverTransferDetection() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-03-01", "Geschenk Tagesgeld", SAVINGS, "-300,00")
                .booked("2026-03-02", "Freund Rueckzahlung", BANK, "-40,00"));

        // A payment to a later own account that was really spent, and a private payment marked as transfer.
        user.assignCategory(user.bookingId(giro, "Geschenk"), user.categoryId("OTHER_EXPENSES"));
        user.assignCategory(user.bookingId(giro, "Freund"), user.categoryId("TRANSFERS"));
        user.createAccount("Tagesgeld", SAVINGS);

        final JsonPath totals = user.bookings(Map.of());
        assertAmount("-300.00", totals, "expenses");

        // Choosing "no category" by hand makes the private payment count as an expense again.
        user.assignCategory(user.bookingId(giro, "Freund"), null);
        assertAmount("-340.00", user.bookings(Map.of()), "expenses");
    }

    @Test
    void tradeRepublicPaymentsAreTransfers() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-03-01", "2026-03-01", "FOLGELASTSCHRIFT", "Trade Republic Bank GmbH", TRADE_REPUBLIC,
                        "-100,00")
                .booked("2026-03-02", "2026-03-02", "GUTSCHR. UEBERWEISUNG", "Trade Republic Bank GmbH",
                        TRADE_REPUBLIC, "250,00"));

        final JsonPath totals = user.bookings(Map.of());
        assertEquals(2, totals.getInt("totalCount"));
        assertAmount("0", totals, "income");
        assertAmount("0", totals, "expenses");
    }

    @Test
    void linkedRefundNetsTheExpenseOutOfBothTotals() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-03-01", "Arbeitgeber Beispiel AG", EMPLOYER, "3.000,00")
                .booked("2026-03-02", "Familie Beispiel", BANK, "1.812,25")
                .booked("2026-03-03", "Airline", SHOP, "-79,90")
                .booked("2026-03-03", "Airline", SHOP, "-1.732,35")
                .booked("2026-03-04", "REWE Markt", SHOP, "-50,25"));
        final List<Integer> flights = user.bookingIds("Airline");
        user.linkRefund(flights.get(0), flights.get(1), user.bookingId(giro, "Familie"));

        final JsonPath all = user.bookings(Map.of());
        assertEquals(5, all.getInt("totalCount"));
        assertAmount("3000.00", all, "income");
        assertAmount("-50.25", all, "expenses");
    }

    @Test
    void partlyRefundedExpenseKeepsItsRemainder() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-03-01", "Restaurant", SHOP, "-90,00")
                .booked("2026-03-02", "Freund Anteil", BANK, "60,00"));
        user.linkRefund(user.bookingId(giro, "Restaurant"), user.bookingId(giro, "Freund"));

        final JsonPath all = user.bookings(Map.of());
        assertAmount("0", all, "income");
        assertAmount("-30.00", all, "expenses");
    }

    @Test
    void refundLargerThanTheExpenseKeepsTheRestAsIncome() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-03-01", "Konzertkarten", SHOP, "-100,00")
                .booked("2026-03-02", "Freund Karten", BANK, "150,00"));
        user.linkRefund(user.bookingId(giro, "Konzertkarten"), user.bookingId(giro, "Freund"));

        final JsonPath all = user.bookings(Map.of());
        assertAmount("50.00", all, "income");
        assertAmount("0", all, "expenses");
    }

    @Test
    void linkAcrossAccountsAndMonthsNetsEachBookingWhereItIs() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        final int card = user.createAccount("Karte", SAVINGS);
        user.importCsv(card, new SparkasseCsv(SAVINGS)
                .booked("2026-03-30", "Airline", SHOP, "-400,00"));
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-04-02", "Familie Beispiel", BANK, "400,00")
                .booked("2026-04-03", "REWE Markt", SHOP, "-20,00"));
        user.linkRefund(user.bookingId(card, "Airline"), user.bookingId(giro, "Familie"));

        final JsonPath march = user.bookings(Map.of("from", "2026-03-01", "to", "2026-03-31"));
        assertAmount("0", march, "expenses");
        final JsonPath april = user.bookings(Map.of("from", "2026-04-01", "to", "2026-04-30"));
        assertAmount("0", april, "income");
        assertAmount("-20.00", april, "expenses");
        final JsonPath cardOnly = user.bookings(Map.of("accountId", card));
        assertEquals(1, cardOnly.getInt("totalCount"));
        assertAmount("0", cardOnly, "expenses");
    }

    @Test
    void categoryFilterSumsTheRemainderOfLinkedBookings() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-03-01", "Hotel", SHOP, "-300,00")
                .booked("2026-03-02", "Familie Beispiel", BANK, "200,00"));
        user.assignCategory(user.bookingId(giro, "Hotel"), user.categoryId("LEISURE"));
        user.assignCategory(user.bookingId(giro, "Familie"), user.categoryId("REFUNDS"));
        user.linkRefund(user.bookingId(giro, "Hotel"), user.bookingId(giro, "Familie"));

        final JsonPath leisure = user.bookings(Map.of("categoryId", user.categoryId("LEISURE")));
        assertEquals(1, leisure.getInt("totalCount"));
        assertAmount("-100.00", leisure, "expenses");
        final JsonPath refunds = user.bookings(Map.of("categoryId", user.categoryId("REFUNDS")));
        assertAmount("0", refunds, "income");
    }

    private void assertExpenses(final TestUser user, final int count, final String expenses) {
        final JsonPath totals = user.bookings(Map.of());
        assertEquals(count, totals.getInt("totalCount"));
        assertAmount(expenses, totals, "expenses");
    }

    /**
     * Giro and savings account of one user in March 2026:
     * <ul>
     * <li>giro: salary +3000.00, rent -1000.00 (uncategorized), groceries -50.25, to savings -500.00,
     * from savings +200.00, Trade Republic savings plan -100.00</li>
     * <li>savings: from giro +500.00, to giro -200.00, interest +1.23 (uncategorized)</li>
     * </ul>
     * Income 3001.23, expenses -1050.25; transfers: income 700.00, expenses -800.00.
     */
    private Setup giroAndSavings() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        final int savings = user.createAccount("Tagesgeld", SAVINGS);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-03-01", "2026-03-01", "Lohn/Gehalt/Rente", "Arbeitgeber Beispiel AG", EMPLOYER,
                        "3.000,00")
                .booked("2026-03-02", "Vermieter Beispiel", LANDLORD, "-1.000,00")
                .booked("2026-03-03", "REWE Markt", SHOP, "-50,25")
                .booked("2026-03-04", "Eigenes Tagesgeld", SAVINGS, "-500,00")
                .booked("2026-03-05", "Eigenes Tagesgeld", SAVINGS, "200,00")
                .booked("2026-03-06", "2026-03-06", "FOLGELASTSCHRIFT", "Trade Republic Bank GmbH", TRADE_REPUBLIC,
                        "-100,00"));
        user.importCsv(savings, new SparkasseCsv(SAVINGS)
                .booked("2026-03-04", "Eigenes Girokonto", GIRO, "500,00")
                .booked("2026-03-05", "Eigenes Girokonto", GIRO, "-200,00")
                .booked("2026-03-31", "Beispielbank Zinsen", BANK, "1,23"));
        return new Setup(user, giro, savings);
    }

    private record Setup(TestUser user, int giro, int savings) {
    }
}
