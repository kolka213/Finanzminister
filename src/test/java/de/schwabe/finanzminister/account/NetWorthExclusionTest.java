package de.schwabe.finanzminister.account;

import static de.schwabe.finanzminister.testsupport.Amounts.assertAmount;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.schwabe.finanzminister.testsupport.SparkasseCsv;
import de.schwabe.finanzminister.testsupport.TestUser;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.path.json.JsonPath;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Accounts excluded from net worth (for example loans) leave the balance history, the net worth and the forecast,
 * while transfers from the remaining accounts to them count as spending in the forecast.
 */
@QuarkusTest
class NetWorthExclusionTest {

    private static final String GIRO = "DE11100000000000000011";
    private static final String LOAN = "DE22100000000000000022";
    private static final String BANK = "DE33100000000000000033";
    private static final BigDecimal DAYS_PER_MONTH = BigDecimal.valueOf(365)
            .divide(BigDecimal.valueOf(12), 10, RoundingMode.HALF_UP);

    @Test
    void accountsAreIncludedByDefaultAndTheFlagCanBeToggled() {
        final TestUser user = TestUser.create();
        final int loan = user.createAccount("Kredit", LOAN);
        assertFalse(this.account(user, loan).getBoolean("excludedFromNetWorth"));

        user.excludeFromNetWorth(loan, true);
        assertTrue(this.account(user, loan).getBoolean("excludedFromNetWorth"));

        user.excludeFromNetWorth(loan, false);
        assertFalse(this.account(user, loan).getBoolean("excludedFromNetWorth"));
    }

    @Test
    void togglingAnotherUsersAccountIsNotFound() {
        final int loan = TestUser.create().createAccount("Kredit", LOAN);
        TestUser.create().request().contentType("application/json")
                .body(Map.of("excluded", true))
                .when().put("/api/accounts/" + loan + "/net-worth-exclusion")
                .then().statusCode(404);
    }

    @Test
    void excludedAccountLeavesBalanceHistoryAndNetWorth() {
        final TestUser user = this.giroWithLoan();
        final String month = YearMonth.now().toString();

        assertAmount("-8000.00", user.dashboard(month, month), "balances[0].balance");
        assertAmount("-8000.00", user.netWorth(month, month), "[0].cash");

        user.excludeFromNetWorth(this.loanId(user), true);

        assertAmount("2000.00", user.dashboard(month, month), "balances[0].balance");
        final JsonPath netWorth = user.netWorth(month, month);
        assertAmount("2000.00", netWorth, "[0].cash");
        assertAmount("2000.00", netWorth, "[0].total");
    }

    @Test
    void forecastLeavesOutTheExcludedAccountButCountsInstalmentsAsSpending() {
        final TestUser user = this.giroWithLoan();
        final LocalDate windowStart = YearMonth.now().minusMonths(3).atDay(1);
        final long days = ChronoUnit.DAYS.between(windowStart, YearMonth.now().minusMonths(1).atEndOfMonth()) + 1;

        // Included: instalments are transfers between own accounts, the monthly loan interest is a contract.
        final JsonPath before = user.forecast(1);
        assertAmount("-8000.00", before, "balance");
        assertAmount("0", before, "variableMonthly");
        assertAmount("30.00", before, "fixedCostsMonthly");

        user.excludeFromNetWorth(this.loanId(user), true);

        // Excluded: the loan balance and interest are gone, the instalments leave the giro account as spending.
        final JsonPath after = user.forecast(1);
        assertAmount("2000.00", after, "balance");
        assertAmount(this.monthly("1500.00", days), after, "variableMonthly");
        assertAmount("0", after, "fixedCostsMonthly");
    }

    /**
     * A giro account paying a monthly instalment of 500.00 to a loan account over the last three full months;
     * the loan account is charged 30.00 interest each month.
     */
    private TestUser giroWithLoan() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        final int loan = user.createAccount("Kredit", LOAN);
        final YearMonth first = YearMonth.now().minusMonths(3);
        final SparkasseCsv giroCsv = new SparkasseCsv(GIRO);
        final SparkasseCsv loanCsv = new SparkasseCsv(LOAN);
        for (int i = 0; i < 3; i++) {
            final String date = first.plusMonths(i).atDay(1).toString();
            giroCsv.booked(date, "Kredit Rate", LOAN, "-500,00");
            loanCsv.booked(date, "Giro Rate", GIRO, "500,00");
            loanCsv.booked(first.plusMonths(i).atDay(15).toString(), "Beispielbank", BANK, "-30,00");
        }
        user.importCsv(giro, giroCsv);
        user.importCsv(loan, loanCsv);
        final String today = LocalDate.now().toString();
        user.setBalance(giro, "2000.00", today);
        user.setBalance(loan, "-10000.00", today);
        return user;
    }

    private int loanId(final TestUser user) {
        return user.request().when().get("/api/accounts")
                .then().statusCode(200).extract().jsonPath()
                .getInt("find { it.iban == '" + LOAN + "' }.id");
    }

    private JsonPath account(final TestUser user, final int accountId) {
        return user.request().when().get("/api/accounts/" + accountId)
                .then().statusCode(200).extract().jsonPath();
    }

    private String monthly(final String total, final long days) {
        return new BigDecimal(total).multiply(DAYS_PER_MONTH)
                .divide(BigDecimal.valueOf(days), 2, RoundingMode.HALF_UP).toPlainString();
    }
}
