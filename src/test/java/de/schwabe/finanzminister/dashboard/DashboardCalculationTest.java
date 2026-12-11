package de.schwabe.finanzminister.dashboard;

import static de.schwabe.finanzminister.testsupport.Amounts.assertAmount;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import de.schwabe.finanzminister.testsupport.SparkasseCsv;
import de.schwabe.finanzminister.testsupport.TestUser;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.path.json.JsonPath;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Key figures of the dashboard: monthly cashflow, totals, savings rate, spending per category, uncategorized
 * count and balance history. Each test uses a user of its own, so the figures are exact.
 */
@QuarkusTest
class DashboardCalculationTest {

    private static final String GIRO = "DE11100000000000000001";
    private static final String SAVINGS = "DE22100000000000000002";
    private static final String EMPLOYER = "DE33100000000000000003";
    private static final String LANDLORD = "DE44100000000000000004";
    private static final String SHOP = "DE66100000000000000006";

    @Test
    void monthlyCashflowLeavesOutTransfersAndFillsEmptyMonths() {
        final TestUser user = this.firstQuarter();
        final JsonPath dashboard = user.dashboard("2026-01", "2026-03");

        assertEquals("2026-01-01", dashboard.getString("from"));
        assertEquals("2026-03-31", dashboard.getString("to"));
        assertEquals(List.of("2026-01", "2026-02", "2026-03"), dashboard.getList("months.month"));
        assertAmount("3120.00", dashboard, "months[0].income");
        assertAmount("1200.00", dashboard, "months[0].expenses");
        assertAmount("1920.00", dashboard, "months[0].net");
        assertAmount("0", dashboard, "months[1].income");
        assertAmount("0", dashboard, "months[1].expenses");
        assertAmount("0", dashboard, "months[1].net");
        assertAmount("3000.00", dashboard, "months[2].income");
        assertAmount("412.99", dashboard, "months[2].expenses");
        assertAmount("2587.01", dashboard, "months[2].net");
    }

    @Test
    void totalsAndSavingsRateAddUpTheMonths() {
        final JsonPath dashboard = this.firstQuarter().dashboard("2026-01", "2026-03");

        assertAmount("6120.00", dashboard, "income");
        assertAmount("1612.99", dashboard, "expenses");
        // (6120.00 - 1612.99) / 6120.00 = 73.64 % -> 74
        assertEquals(74, dashboard.getInt("savingsRate"));
    }

    @Test
    void savingsRateIsMissingWithoutIncomeAndNegativeWhenSpendingMore() {
        final TestUser user = this.firstQuarter();

        final JsonPath april = user.dashboard("2026-04", "2026-04");
        assertAmount("0", april, "income");
        assertAmount("500.00", april, "expenses");
        assertNull(april.get("savingsRate"));

        // (100.00 - 150.00) / 100.00 = -50 %
        final JsonPath may = user.dashboard("2026-05", "2026-05");
        assertAmount("100.00", may, "income");
        assertAmount("150.00", may, "expenses");
        assertEquals(-50, may.getInt("savingsRate"));
    }

    @Test
    void emptyPeriodHasZeroFigures() {
        final JsonPath february = this.firstQuarter().dashboard("2026-02", "2026-02");

        assertAmount("0", february, "income");
        assertAmount("0", february, "expenses");
        assertNull(february.get("savingsRate"));
        assertEquals(List.of(), february.getList("categories"));
        assertEquals(0, february.getInt("uncategorizedCount"));
    }

    @Test
    void periodBoundariesFollowTheBookingDate() {
        final TestUser user = this.firstQuarter();

        // The credit on 31 January belongs to January only.
        final JsonPath february = user.dashboard("2026-02", "2026-03");
        assertAmount("3000.00", february, "income");

        // A start after the end shows the end month only.
        final JsonPath swapped = user.dashboard("2026-03", "2026-01");
        assertEquals(List.of("2026-01"), swapped.getList("months.month"));
        assertAmount("3120.00", swapped, "income");
    }

    @Test
    void spendingPerCategoryNetsRefundsAndKeepsUncategorizedDebits() {
        final JsonPath dashboard = this.firstQuarter().dashboard("2026-01", "2026-03");

        // Uncategorized: 1000.00 + 100.00; the uncategorized credit of 100.00 is income and does not offset it.
        // Groceries: 200.00 - 20.00 refund + 300.00. Salary and transfers are no spending.
        assertEquals(List.of("Uncategorized", "Lebensmittel", "Abos & Streaming"),
                dashboard.getList("categories.name"));
        assertAmount("1100.00", dashboard, "categories[0].amount");
        assertAmount("480.00", dashboard, "categories[1].amount");
        assertAmount("12.99", dashboard, "categories[2].amount");
    }

    @Test
    void categoryWhoseRefundsExceedItsSpendingIsLeftOut() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-06-01", "REWE Markt", SHOP, "-10,00")
                .booked("2026-06-02", "REWE Markt Rueckgabe", SHOP, "30,00"));
        user.assignCategory(user.bookingId(giro, "Rueckgabe"), user.categoryId("GROCERIES"));

        final JsonPath june = user.dashboard("2026-06", "2026-06");
        assertEquals(List.of(), june.getList("categories"));
        assertAmount("30.00", june, "income");
        assertAmount("10.00", june, "expenses");
    }

    @Test
    void linkedRefundNetsOutOfCashflowSavingsRateAndCategories() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-11-01", "2026-11-01", "Lohn/Gehalt/Rente", "Arbeitgeber Beispiel AG", EMPLOYER,
                        "3.000,00")
                .booked("2026-11-19", "Familie Beispiel", LANDLORD, "6.817,12")
                .booked("2026-11-21", "Airline", SHOP, "-1.732,35")
                .booked("2026-11-21", "Airline", SHOP, "-1.732,35")
                .booked("2026-11-21", "Airline", SHOP, "-1.732,35")
                .booked("2026-11-21", "Airline", SHOP, "-1.300,47")
                .booked("2026-11-21", "Airline", SHOP, "-79,90")
                .booked("2026-11-21", "Airline", SHOP, "-79,90")
                .booked("2026-11-21", "Airline", SHOP, "-79,90")
                .booked("2026-11-21", "Airline", SHOP, "-79,90")
                .booked("2026-11-22", "REWE Markt", SHOP, "-600,00"));
        final List<Integer> flights = user.bookingIds("Airline");
        flights.forEach(flight -> user.assignCategory(flight, user.categoryId("LEISURE")));
        final Integer[] linked = Stream.concat(flights.stream(),
                Stream.of(user.bookingId(giro, "Familie"))).toArray(Integer[]::new);
        user.linkRefund(linked);

        final JsonPath november = user.dashboard("2026-11", "2026-11");
        assertAmount("3000.00", november, "months[0].income");
        assertAmount("600.00", november, "months[0].expenses");
        assertAmount("3000.00", november, "income");
        assertAmount("600.00", november, "expenses");
        // (3000.00 - 600.00) / 3000.00 = 80 %
        assertEquals(80, november.getInt("savingsRate"));
        assertEquals(List.of("Lebensmittel"), november.getList("categories.name"));
        assertAmount("600.00", november, "categories[0].amount");
    }

    @Test
    void partlyRefundedExpenseKeepsItsRemainderInItsCategory() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-07-01", "Restaurant", SHOP, "-90,00")
                .booked("2026-07-02", "Freund Anteil", LANDLORD, "60,00"));
        user.assignCategory(user.bookingId(giro, "Restaurant"), user.categoryId("EATING_OUT"));
        user.linkRefund(user.bookingId(giro, "Restaurant"), user.bookingId(giro, "Freund"));

        final JsonPath july = user.dashboard("2026-07", "2026-07");
        assertAmount("0", july, "income");
        assertAmount("30.00", july, "expenses");
        assertNull(july.get("savingsRate"));
        assertAmount("30.00", july, "categories[0].amount");
    }

    @Test
    void refundInTheNextMonthReducesThatMonthsIncome() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-08-30", "Airline", SHOP, "-400,00")
                .booked("2026-09-02", "Familie Beispiel", LANDLORD, "500,00"));
        user.linkRefund(user.bookingId(giro, "Airline"), user.bookingId(giro, "Familie"));

        final JsonPath dashboard = user.dashboard("2026-08", "2026-09");
        assertAmount("0", dashboard, "months[0].expenses");
        assertAmount("100.00", dashboard, "months[1].income");
        assertAmount("100.00", dashboard, "income");
        assertEquals(List.of(), dashboard.getList("categories"));
    }

    @Test
    void countsUncategorizedBookingsInThePeriod() {
        final TestUser user = this.firstQuarter();

        assertEquals(3, user.dashboard("2026-01", "2026-03").getInt("uncategorizedCount"));
        assertEquals(2, user.dashboard("2026-01", "2026-01").getInt("uncategorizedCount"));
        assertEquals(3, user.dashboard("2026-04", "2026-05").getInt("uncategorizedCount"));
    }

    @Test
    void balanceHistoryRunsFromTheReferenceBalanceWithBookedTransactionsOnly() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        final int savings = user.createAccount("Tagesgeld", SAVINGS);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-01-10", "Laden Eins", SHOP, "-100,00")
                .booked("2026-02-10", "Kaeufer Beispiel", SHOP, "50,00")
                .pending("2026-02-20", "Laden Zwei", SHOP, "-999,00")
                .booked("2026-03-05", "Eigenes Tagesgeld", SAVINGS, "-200,00"));
        user.importCsv(savings, new SparkasseCsv(SAVINGS)
                .booked("2026-03-05", "Eigenes Girokonto", GIRO, "200,00"));
        user.setBalance(giro, "1000.00", "2026-02-28");
        user.setBalance(savings, "300.00", "2026-03-31");

        final JsonPath dashboard = user.dashboard("2026-01", "2026-03");
        assertEquals(List.of("2026-01-31", "2026-02-28", "2026-03-31"), dashboard.getList("balances.date"));
        // Giro: backwards 1000.00 - 50.00, savings: backwards 300.00 - 200.00
        assertAmount("1050.00", dashboard, "balances[0].balance");
        assertAmount("1100.00", dashboard, "balances[1].balance");
        // Giro: forwards 1000.00 - 200.00, savings 300.00; the transfer moves money but does not change the sum.
        assertAmount("1100.00", dashboard, "balances[2].balance");
        // The pending booking is not in the balance, but it counts as an expense of its month.
        assertAmount("999.00", dashboard, "months[1].expenses");
    }

    @Test
    void balanceHistoryIsEmptyWithoutAnyReferenceBalance() {
        final JsonPath dashboard = this.firstQuarter().dashboard("2026-01", "2026-03");
        assertEquals(List.of(), dashboard.getList("balances"));
    }

    /**
     * One user with giro and savings account:
     * <ul>
     * <li>January: salary +3000.00, rent -1000.00 (uncategorized), groceries -200.00, groceries refund +20.00
     * (set by hand), to savings -500.00, private sale +100.00 on the 31st (uncategorized)</li>
     * <li>February: nothing</li>
     * <li>March: salary +3000.00, groceries -300.00, Netflix -12.99, flea market -100.00 on the 31st
     * (uncategorized)</li>
     * <li>April: rent -500.00 (uncategorized); May: private sale +100.00, flea market -150.00 (uncategorized)</li>
     * </ul>
     */
    private TestUser firstQuarter() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        final int savings = user.createAccount("Tagesgeld", SAVINGS);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-01-01", "2026-01-01", "Lohn/Gehalt/Rente", "Arbeitgeber Beispiel AG", EMPLOYER,
                        "3.000,00")
                .booked("2026-01-02", "Vermieter Beispiel", LANDLORD, "-1.000,00")
                .booked("2026-01-03", "REWE Markt", SHOP, "-200,00")
                .booked("2026-01-04", "REWE Markt Rueckgabe", SHOP, "20,00")
                .booked("2026-01-05", "Eigenes Tagesgeld", SAVINGS, "-500,00")
                .booked("2026-01-31", "Kaeufer Beispiel", SHOP, "100,00")
                .booked("2026-03-01", "2026-03-01", "Lohn/Gehalt/Rente", "Arbeitgeber Beispiel AG", EMPLOYER,
                        "3.000,00")
                .booked("2026-03-02", "REWE Markt", SHOP, "-300,00")
                .booked("2026-03-03", "Netflix International", SHOP, "-12,99")
                .booked("2026-03-31", "Flohmarkt Beispiel", SHOP, "-100,00")
                .booked("2026-04-01", "Vermieter Beispiel", LANDLORD, "-500,00")
                .booked("2026-05-01", "Kaeufer Beispiel", SHOP, "100,00")
                .booked("2026-05-02", "Flohmarkt Beispiel", SHOP, "-150,00"));
        user.importCsv(savings, new SparkasseCsv(SAVINGS)
                .booked("2026-01-05", "Eigenes Girokonto", GIRO, "500,00"));
        user.assignCategory(user.bookingId(giro, "Rueckgabe"), user.categoryId("GROCERIES"));
        return user;
    }
}
