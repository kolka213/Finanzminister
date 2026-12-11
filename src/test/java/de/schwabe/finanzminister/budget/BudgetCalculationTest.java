package de.schwabe.finanzminister.budget;

import static de.schwabe.finanzminister.testsupport.Amounts.assertAmount;
import static org.junit.jupiter.api.Assertions.assertEquals;

import de.schwabe.finanzminister.testsupport.SparkasseCsv;
import de.schwabe.finanzminister.testsupport.TestUser;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.path.json.JsonPath;
import org.junit.jupiter.api.Test;

/**
 * Spending against monthly budgets. Each test uses a user of its own, so the figures are exact.
 */
@QuarkusTest
class BudgetCalculationTest {

    private static final String GIRO = "DE11100000000000000001";
    private static final String SHOP = "DE66100000000000000006";
    private static final String NEIGHBOUR = "DE77100000000000000007";
    private static final String GROCERIES = "budgets.find { it.categoryCode == 'GROCERIES' }.";
    private static final String SUBSCRIPTIONS = "budgets.find { it.categoryCode == 'SUBSCRIPTIONS' }.";
    private static final String HOUSING = "budgets.find { it.categoryCode == 'HOUSING' }.";
    private static final String LEISURE = "budgets.find { it.categoryCode == 'LEISURE' }.";

    @Test
    void spentNetsRefundsWithinTheMonth() {
        final JsonPath january = this.withBudgets().budgets("2026-01");

        // 200.00 - 20.00 refund + 100.00 on the last day of the month
        assertAmount("280.00", january, GROCERIES + "spent");
        assertAmount("120.00", january, GROCERIES + "remaining");
        assertEquals(70, january.getInt(GROCERIES + "percent"));
    }

    @Test
    void percentIsRoundedHalfUp() {
        final JsonPath january = this.withBudgets().budgets("2026-01");

        // 12.99 / 20.00 = 64.95 % -> 65
        assertAmount("12.99", january, SUBSCRIPTIONS + "spent");
        assertAmount("7.01", january, SUBSCRIPTIONS + "remaining");
        assertEquals(65, january.getInt(SUBSCRIPTIONS + "percent"));
    }

    @Test
    void budgetWithoutBookingsIsUntouched() {
        final JsonPath january = this.withBudgets().budgets("2026-01");

        assertAmount("0", january, HOUSING + "spent");
        assertAmount("1000.00", january, HOUSING + "remaining");
        assertEquals(0, january.getInt(HOUSING + "percent"));
    }

    @Test
    void totalsAddUpAllBudgets() {
        final JsonPath january = this.withBudgets().budgets("2026-01");

        assertAmount("1420.00", january, "totalLimit");
        assertAmount("292.99", january, "totalSpent");
    }

    @Test
    void overspendingGivesNegativeRemainderAndMoreThanHundredPercent() {
        final JsonPath february = this.withBudgets().budgets("2026-02");

        assertAmount("500.00", february, GROCERIES + "spent");
        assertAmount("-100.00", february, GROCERIES + "remaining");
        assertEquals(125, february.getInt(GROCERIES + "percent"));
    }

    @Test
    void refundsAloneNeverMakeSpendingNegative() {
        final JsonPath march = this.withBudgets().budgets("2026-03");

        assertAmount("0", march, GROCERIES + "spent");
        assertAmount("400.00", march, GROCERIES + "remaining");
        assertEquals(0, march.getInt(GROCERIES + "percent"));
    }

    @Test
    void otherUsersBookingsDoNotCount() {
        final TestUser user = this.withBudgets();
        final TestUser other = TestUser.create();
        final int otherGiro = other.createAccount("Giro", GIRO);
        other.importCsv(otherGiro, new SparkasseCsv(GIRO).booked("2026-01-10", "REWE Markt", SHOP, "-1.000,00"));

        assertAmount("280.00", user.budgets("2026-01"), GROCERIES + "spent");
    }

    @Test
    void linkedRefundReducesTheBudgetOfTheExpense() {
        final TestUser user = this.withBudgets();
        final int giro = user.request().when().get("/api/accounts").then().statusCode(200).extract().path("[0].id");
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-01-20", "Grillfest Einkauf", SHOP, "-150,00")
                .booked("2026-01-22", "Nachbar Anteil", NEIGHBOUR, "100,00"));
        user.assignCategory(user.bookingId(giro, "Grillfest"), user.categoryId("GROCERIES"));
        user.linkRefund(user.bookingId(giro, "Grillfest"), user.bookingId(giro, "Nachbar"));

        final JsonPath january = user.budgets("2026-01");
        // 280.00 as before plus the 50.00 that the neighbour did not pay back
        assertAmount("330.00", january, GROCERIES + "spent");
        assertAmount("70.00", january, GROCERIES + "remaining");
    }

    @Test
    void refundInAnotherCategoryStillNetsTheExpense() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-05-03", "Hotel", SHOP, "-300,00")
                .booked("2026-06-01", "Familie Beispiel", NEIGHBOUR, "300,00"));
        user.assignCategory(user.bookingId(giro, "Hotel"), user.categoryId("LEISURE"));
        user.assignCategory(user.bookingId(giro, "Familie"), user.categoryId("REFUNDS"));
        user.saveBudget("LEISURE", "200.00");
        user.linkRefund(user.bookingId(giro, "Hotel"), user.bookingId(giro, "Familie"));

        final JsonPath may = user.budgets("2026-05");
        assertAmount("0", may, LEISURE + "spent");
        assertEquals(0, may.getInt(LEISURE + "percent"));
    }

    /**
     * Budgets: groceries 400.00, subscriptions 20.00, housing 1000.00.
     * January: groceries -200.00, refund +20.00 (set by hand), -100.00 on the 31st, Netflix -12.99.
     * February: groceries -500.00 on the 1st. March: groceries refund +50.00 only (set by hand).
     */
    private TestUser withBudgets() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-01-03", "REWE Markt", SHOP, "-200,00")
                .booked("2026-01-04", "REWE Markt Rueckgabe Januar", SHOP, "20,00")
                .booked("2026-01-15", "Netflix International", SHOP, "-12,99")
                .booked("2026-01-31", "REWE Markt", SHOP, "-100,00")
                .booked("2026-02-01", "REWE Markt", SHOP, "-500,00")
                .booked("2026-03-05", "REWE Markt Rueckgabe Maerz", SHOP, "50,00"));
        user.assignCategory(user.bookingId(giro, "Rueckgabe Januar"), user.categoryId("GROCERIES"));
        user.assignCategory(user.bookingId(giro, "Rueckgabe Maerz"), user.categoryId("GROCERIES"));
        user.saveBudget("GROCERIES", "400.00");
        user.saveBudget("SUBSCRIPTIONS", "20.00");
        user.saveBudget("HOUSING", "1000.00");
        return user;
    }
}
