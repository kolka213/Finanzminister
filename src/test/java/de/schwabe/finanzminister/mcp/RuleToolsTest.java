package de.schwabe.finanzminister.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import de.schwabe.finanzminister.testsupport.McpCalls;
import de.schwabe.finanzminister.testsupport.SparkasseCsv;
import de.schwabe.finanzminister.testsupport.TestUser;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.path.json.JsonPath;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

@QuarkusTest
class RuleToolsTest {

    private static final String GIRO = "DE11100000000000000001";
    private static final String FAMILY = "DE44100000000000000004";
    private static final String AIRLINE = "DE77100000000000000007";
    private static final String EMPLOYER = "DE55100000000000000005";
    private static final String SALARY_TEXT = "LOHN  GEHALT";

    @Test
    void suggestRuleChangesNothing() {
        final TestUser user = this.withFlights();
        final int rulesBefore = this.ruleCount(user);

        final JsonPath proposal = McpCalls.call(user, "suggestRule",
                Map.of("transactionId", user.bookingIds("Finnair").get(0)));

        assertEquals("COUNTERPARTY_NAME", proposal.getString("field"));
        assertEquals("EQUALS", proposal.getString("matchType"));
        assertEquals("Finnair Oyj", proposal.getString("pattern"));
        assertEquals(3, proposal.getInt("matchingTransactions"));
        assertEquals(rulesBefore, this.ruleCount(user));
    }

    @Test
    void createRuleRecategorizesNonManual() {
        final TestUser user = this.withFlights();
        final List<Integer> flights = user.bookingIds("Finnair");
        user.assignCategory(flights.get(2), user.categoryId("SHOPPING"));
        final int rulesBefore = this.ruleCount(user);

        final JsonPath created = McpCalls.call(user, "createRule",
                Map.of("transactionId", flights.get(0), "categoryId", user.categoryId("LEISURE")));

        assertEquals("Finnair Oyj", created.getString("rule.pattern"));
        assertNull(created.get("previousCategoryName"));
        assertEquals(rulesBefore + 1, this.ruleCount(user));
        assertEquals(List.of("SHOPPING", "LEISURE", "LEISURE"),
                user.bookings(Map.of("search", "Finnair")).getList("items.categoryCode"));
    }

    @Test
    void createRuleReportsPreviousCategory() {
        final TestUser user = this.withFlights();
        final int flight = user.bookingIds("Finnair").get(0);
        final JsonPath first = McpCalls.call(user, "createRule",
                Map.of("transactionId", flight, "categoryId", user.categoryId("LEISURE")));

        final JsonPath second = McpCalls.call(user, "createRule",
                Map.of("transactionId", flight, "categoryId", user.categoryId("SHOPPING")));

        assertEquals(first.getString("rule.categoryName"), second.getString("previousCategoryName"));
        assertEquals(first.getInt("rule.id"), second.getInt("rule.id"));
        assertEquals("SHOPPING", second.getString("rule.categoryCode"));
    }

    @Test
    void createRuleRejectsTransferWhenAMatchingTransactionIsRefundLinked() {
        final TestUser user = this.withFlights();
        final int giro = user.bookings(Map.of()).getInt("items[0].accountId");
        user.importCsv(giro, new SparkasseCsv(GIRO).booked("2026-11-25", "Familie Beispiel", FAMILY, "120,00"));
        final List<Integer> flights = user.bookingIds("Finnair");
        user.linkRefund(flights.get(2), user.bookingIds("Familie Beispiel").get(0));
        final int rulesBefore = this.ruleCount(user);

        assertEquals("The rule would turn refund-linked transactions into transfers; remove their refund links first",
                McpCalls.error(user, "createRule",
                Map.of("transactionId", flights.get(0), "categoryId", user.categoryId("TRANSFERS"))));

        assertEquals(rulesBefore, this.ruleCount(user));
        assertEquals(List.of(), user.bookings(Map.of("categoryId", user.categoryId("TRANSFERS"))).getList("items"));
    }

    @Test
    void transactionWithoutCounterpartyGivesNoRule() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO).booked("2026-11-02", "", "", "-20,00"));
        final int booking = user.bookings(Map.of()).getInt("items[0].id");

        assertEquals("No rule can be derived from this transaction",
                McpCalls.error(user, "suggestRule", Map.of("transactionId", booking)));
        assertEquals("Transaction not found",
                McpCalls.error(TestUser.create(), "suggestRule", Map.of("transactionId", booking)));
    }

    @Test
    void previewPatternRuleCountsMatchesAndChangesNothing() {
        final TestUser user = this.withSalaries();
        final int rulesBefore = this.ruleCount(user);

        final JsonPath preview = McpCalls.call(user, "previewPatternRule",
                Map.of("field", "BOOKING_TEXT", "matchType", "EQUALS", "pattern", " lohn  gehalt "));

        assertEquals("BOOKING_TEXT", preview.getString("field"));
        assertEquals("lohn  gehalt", preview.getString("pattern"));
        assertEquals(2, preview.getInt("matchingTransactions"));
        assertEquals(rulesBefore, this.ruleCount(user));
    }

    @Test
    void createPatternRuleRecategorizesNonManual() {
        final TestUser user = this.withSalaries();
        final List<Integer> salaries = user.bookingIds("Arbeitgeber");
        user.assignCategory(salaries.get(1), user.categoryId("OTHER_INCOME"));

        final JsonPath created = McpCalls.call(user, "createPatternRule", Map.of("field", "BOOKING_TEXT",
                "matchType", "CONTAINS", "pattern", "LOHN  GEHALT", "categoryId", user.categoryId("SALARY")));

        assertEquals("BOOKING_TEXT", created.getString("rule.field"));
        assertEquals("CONTAINS", created.getString("rule.matchType"));
        assertEquals("LOHN  GEHALT", created.getString("rule.pattern"));
        assertNull(created.get("previousCategoryName"));
        final JsonPath bookings = user.bookings(Map.of("search", "Arbeitgeber"));
        assertEquals("SALARY", this.categoryCode(bookings, salaries.get(0)));
        assertEquals("OTHER_INCOME", this.categoryCode(bookings, salaries.get(1)));
    }

    @Test
    void patternRulesRejectBlankAndInvalidPatterns() {
        final TestUser user = TestUser.create();
        final int rulesBefore = this.ruleCount(user);
        final String message = "The rule pattern is empty or not a valid regular expression";

        assertEquals(message, McpCalls.error(user, "previewPatternRule",
                Map.of("field", "PURPOSE", "matchType", "CONTAINS", "pattern", "  ")));
        assertEquals(message, McpCalls.error(user, "createPatternRule", Map.of("field", "PURPOSE",
                "matchType", "REGEX", "pattern", "(unclosed", "categoryId", user.categoryId("SALARY"))));
        assertEquals(rulesBefore, this.ruleCount(user));
    }

    @Test
    void createPatternRuleRejectsTransferWhenAMatchingTransactionIsRefundLinked() {
        final TestUser user = this.withFlights();
        final int giro = user.bookings(Map.of()).getInt("items[0].accountId");
        user.importCsv(giro, new SparkasseCsv(GIRO).booked("2026-11-25", "Familie Beispiel", FAMILY, "120,00"));
        user.linkRefund(user.bookingIds("Finnair").get(2), user.bookingIds("Familie Beispiel").get(0));

        assertEquals("The rule would turn refund-linked transactions into transfers; remove their refund links first",
                McpCalls.error(user, "createPatternRule", Map.of("field", "COUNTERPARTY_NAME", "matchType",
                        "CONTAINS", "pattern", "finnair", "categoryId", user.categoryId("TRANSFERS"))));
    }

    private TestUser withSalaries() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-10-30", "2026-10-30", SALARY_TEXT, "Arbeitgeber Beispiel GmbH", EMPLOYER, "2.500,00")
                .booked("2026-11-27", "2026-11-27", SALARY_TEXT, "Arbeitgeber Beispiel GmbH", EMPLOYER, "2.500,00")
                .booked("2026-11-28", "Finnair Oyj", AIRLINE, "-120,00"));
        return user;
    }

    private String categoryCode(final JsonPath bookings, final int bookingId) {
        return bookings.getString("items.find { it.id == " + bookingId + " }.categoryCode");
    }

    private int ruleCount(final TestUser user) {
        return user.request().get("/api/rules").then().extract().jsonPath().getList("$").size();
    }

    private TestUser withFlights() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-11-02", "Finnair Oyj", AIRLINE, "-3.408,56")
                .booked("2026-11-03", "Finnair Oyj", AIRLINE, "-3.408,56")
                .booked("2026-11-20", "Finnair Oyj", AIRLINE, "-120,00"));
        return user;
    }
}
