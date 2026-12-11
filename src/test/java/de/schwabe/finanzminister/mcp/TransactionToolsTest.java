package de.schwabe.finanzminister.mcp;

import static de.schwabe.finanzminister.testsupport.Amounts.assertAmount;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.schwabe.finanzminister.testsupport.McpCalls;
import de.schwabe.finanzminister.testsupport.SparkasseCsv;
import de.schwabe.finanzminister.testsupport.TestUser;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.path.json.JsonPath;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

@QuarkusTest
class TransactionToolsTest {

    private static final String GIRO = "DE11100000000000000001";
    private static final String SHOP = "DE66100000000000000006";
    private static final String FAMILY = "DE44100000000000000004";

    @Test
    void searchMatchesTheRestApi() {
        final TestUser user = this.withBookings();

        final JsonPath tool = McpCalls.call(user, "searchTransactions",
                Map.of("from", "2026-03-01", "to", "2026-03-31", "search", "laden"));
        final JsonPath rest = user.bookings(Map.of("from", "2026-03-01", "to", "2026-03-31", "search", "laden"));
        assertEquals(rest.getInt("totalCount"), tool.getInt("totalCount"));
        assertAmount(rest.getString("expenses"), tool, "expenses");
        assertEquals(rest.getList("items.id"), tool.getList("items.id"));

        final JsonPath uncategorized = McpCalls.call(user, "searchTransactions", Map.of("uncategorizedOnly", true));
        assertEquals(user.bookings(Map.of("uncategorized", true)).getInt("totalCount"),
                uncategorized.getInt("totalCount"));
    }

    @Test
    void searchCapsThePageSizeAt200() {
        final JsonPath result = McpCalls.call(this.withBookings(), "searchTransactions", Map.of("size", 1000));
        assertEquals(200, result.getInt("size"));
    }

    @Test
    void invalidDateIsAToolError() {
        assertEquals("Invalid date",
                McpCalls.error(this.withBookings(), "searchTransactions", Map.of("from", "nov")));
    }

    @Test
    void categorizeSetsManualCategoriesWithoutRules() {
        final TestUser user = this.withBookings();
        final int rulesBefore = user.request().get("/api/rules").then().extract().jsonPath().getList("$").size();
        final List<Integer> shops = user.bookingIds("Laden");

        final JsonPath result = McpCalls.call(user, "categorizeTransactions",
                Map.of("transactionIds", shops, "categoryId", user.categoryId("SHOPPING")));

        assertEquals(3, result.getInt("changed"));
        final JsonPath after = user.bookings(Map.of("search", "Laden"));
        assertEquals(List.of("SHOPPING", "SHOPPING", "SHOPPING"), after.getList("items.categoryCode"));
        assertEquals(List.of(true, true, true), after.getList("items.categoryManual"));
        assertEquals(rulesBefore,
                user.request().get("/api/rules").then().extract().jsonPath().getList("$").size());
    }

    @Test
    void categorizeWithoutCategoryRemovesIt() {
        final TestUser user = this.withBookings();
        final int shop = user.bookingIds("Laden").get(0);
        user.assignCategory(shop, user.categoryId("SHOPPING"));

        final Map<String, Object> arguments = new HashMap<>();
        arguments.put("transactionIds", List.of(shop));
        McpCalls.call(user, "categorizeTransactions", arguments);

        assertNull(user.bookings(Map.of("search", "Laden", "size", 1)).get("items.find { it.id == " + shop
                + " }.categoryId"));
    }

    @Test
    void categorizeIsAllOrNothing() {
        final TestUser user = this.withBookings();
        final int shop = user.bookingIds("Laden").get(0);

        assertEquals("Transaction 999999999 not found", McpCalls.error(user, "categorizeTransactions",
                Map.of("transactionIds", List.of(shop, 999_999_999), "categoryId", user.categoryId("SHOPPING"))));
        assertEquals(0, user.bookings(Map.of("categoryId", user.categoryId("SHOPPING"))).getInt("totalCount"));
    }

    @Test
    void missingIdIsAToolError() {
        final TestUser user = this.withBookings();
        final List<Integer> ids = new ArrayList<>(List.of(user.bookingIds("Laden").get(0)));
        ids.add(null);

        assertEquals("Transaction ids must not be empty", McpCalls.error(user, "categorizeTransactions",
                Map.of("transactionIds", ids, "categoryId", user.categoryId("SHOPPING"))));
        assertEquals(0, user.bookings(Map.of("categoryId", user.categoryId("SHOPPING"))).getInt("totalCount"));
    }

    @Test
    void categorizeRejectsOtherUsersTransactions() {
        final TestUser owner = this.withBookings();
        final int foreign = owner.bookingIds("Laden").get(0);
        final TestUser other = TestUser.create();

        assertEquals("Transaction " + foreign + " not found", McpCalls.error(other, "categorizeTransactions",
                Map.of("transactionIds", List.of(foreign), "categoryId", other.categoryId("SHOPPING"))));
        assertEquals(0, owner.bookings(Map.of("categoryId", owner.categoryId("SHOPPING"))).getInt("totalCount"));
    }

    @Test
    void categorizeRejectsTransferOnLinkedTransaction() {
        final TestUser user = this.withBookings();
        final int refund = user.bookingIds("Familie").get(0);
        final int shop = user.bookingIds("Laden").get(0);
        user.linkRefund(shop, refund);

        assertEquals("Transfers between your own accounts cannot be linked as refunds",
                McpCalls.error(user, "categorizeTransactions",
                        Map.of("transactionIds", List.of(refund), "categoryId", user.categoryId("TRANSFERS"))));
        assertAmount("0", user.bookings(Map.of("search", "Familie")), "income");
    }

    @Test
    void tooManyIdsAreRejected() {
        final List<Integer> ids = IntStream.rangeClosed(1, 201).boxed().toList();
        assertTrue(McpCalls.error(this.withBookings(), "categorizeTransactions", Map.of("transactionIds", ids))
                .startsWith("At most 200"));
    }

    /**
     * March 2026: two shop payments of -20.00 and -30.00, a family transfer of +20.00 and a payment in April.
     */
    private TestUser withBookings() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-03-02", "Laden Eins", SHOP, "-20,00")
                .booked("2026-03-05", "Laden Zwei", SHOP, "-30,00")
                .booked("2026-03-06", "Familie", FAMILY, "20,00")
                .booked("2026-04-01", "Laden April", SHOP, "-10,00"));
        return user;
    }
}
