package de.schwabe.finanzminister.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.schwabe.finanzminister.testsupport.McpCalls;
import de.schwabe.finanzminister.testsupport.SparkasseCsv;
import de.schwabe.finanzminister.testsupport.TestUser;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.path.json.JsonPath;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Each report tool returns the same figures as the REST endpoint behind the corresponding page.
 */
@QuarkusTest
class ReportToolsTest {

    private static final String GIRO = "DE11100000000000000001";
    private static final String EMPLOYER = "DE33100000000000000003";
    private static final String SHOP = "DE66100000000000000006";

    @Test
    void cashflowMatchesTheDashboard() {
        final TestUser user = this.withData();
        final JsonPath tool = McpCalls.call(user, "getCashflow", Map.of("fromMonth", "2026-01", "toMonth", "2026-03"));
        assertEquals(this.rest(user, "/api/dashboard?from=2026-01&to=2026-03").getMap("$"), tool.getMap("$"));
    }

    @Test
    void budgetsContractsAndGoalsMatchTheirPages() {
        final TestUser user = this.withData();
        assertEquals(this.rest(user, "/api/budgets?month=2026-03").getMap("$"),
                McpCalls.call(user, "getBudgets", Map.of("month", "2026-03")).getMap("$"));
        assertEquals(this.rest(user, "/api/contracts").getMap("$"),
                McpCalls.call(user, "getContracts", Map.of()).getMap("$"));
        assertEquals(this.rest(user, "/api/savings-goals").getList("$"),
                McpCalls.call(user, "getSavingsGoals", Map.of()).getList("savingsGoals"));
    }

    @Test
    void forecastPortfolioAndNetWorthMatchTheirPages() {
        final TestUser user = this.withData();
        assertEquals(this.rest(user, "/api/forecast?months=6").getMap("$"),
                McpCalls.call(user, "getForecast", Map.of("months", 6)).getMap("$"));
        assertEquals(this.rest(user, "/api/portfolio").getMap("$"),
                McpCalls.call(user, "getPortfolio", Map.of()).getMap("$"));
        assertEquals(this.rest(user, "/api/portfolio/net-worth?from=2026-01&to=2026-03").getList("$"),
                McpCalls.call(user, "getNetWorth", Map.of("fromMonth", "2026-01", "toMonth", "2026-03"))
                        .getList("points"));
    }

    @Test
    void invalidMonthsAreToolErrors() {
        final TestUser user = TestUser.create();
        assertEquals("Invalid date", McpCalls.error(user, "getBudgets", Map.of("month", "2026-13")));
        assertEquals("Invalid date", McpCalls.error(user, "getCashflow", Map.of("fromMonth", "nov", "toMonth", "2026-03")));
        assertEquals("Invalid date",
                McpCalls.error(user, "getNetWorth", Map.of("fromMonth", "2026-04", "toMonth", "2026-03")));
    }

    @Test
    void monthRangesAreCappedAtTenYears() {
        final TestUser user = TestUser.create();
        assertEquals("At most 120 months per call",
                McpCalls.error(user, "getNetWorth", Map.of("fromMonth", "2016-03", "toMonth", "2026-03")));
        assertEquals("At most 120 months per call",
                McpCalls.error(user, "getCashflow", Map.of("fromMonth", "0001-01", "toMonth", "9999-12")));
        McpCalls.call(user, "getCashflow", Map.of("fromMonth", "2016-04", "toMonth", "2026-03"));
    }

    private JsonPath rest(final TestUser user, final String path) {
        return user.request().when().get(path).then().statusCode(200).extract().jsonPath();
    }

    private TestUser withData() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.setBalance(giro, "1000.00", "2026-03-31");
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-01-01", "2026-01-01", "Lohn/Gehalt/Rente", "Arbeitgeber Beispiel AG", EMPLOYER,
                        "3.000,00")
                .booked("2026-03-03", "REWE Markt", SHOP, "-50,25")
                .booked("2026-03-15", "Netflix International", SHOP, "-12,99"));
        user.saveBudget("GROCERIES", "400.00");
        return user;
    }
}
