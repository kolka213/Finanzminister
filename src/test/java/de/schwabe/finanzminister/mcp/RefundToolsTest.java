package de.schwabe.finanzminister.mcp;

import static de.schwabe.finanzminister.testsupport.Amounts.assertAmount;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.schwabe.finanzminister.testsupport.McpCalls;
import de.schwabe.finanzminister.testsupport.SparkasseCsv;
import de.schwabe.finanzminister.testsupport.TestUser;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.path.json.JsonPath;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

@QuarkusTest
class RefundToolsTest {

    private static final String GIRO = "DE11100000000000000001";
    private static final String AIRLINE = "DE33100000000000000003";
    private static final String FAMILY = "DE44100000000000000004";
    private static final String SHOP = "DE66100000000000000006";

    @Test
    void candidatesSuggestTheExactMatch() {
        final TestUser user = this.flightsAndRefund();
        final JsonPath candidates = McpCalls.call(user, "findRefundCandidates",
                Map.of("transactionId", this.refund(user)));
        assertEquals(user.bookingIds("Airline"),
                candidates.getList("suggestedBookingIds", Integer.class).stream().sorted().toList());
    }

    @Test
    void linkNetsOutTheTotals() {
        final TestUser user = this.flightsAndRefund();
        final List<Integer> flights = user.bookingIds("Airline");

        final JsonPath link = McpCalls.call(user, "linkRefund",
                Map.of("transactionIds", List.of(flights.get(0), flights.get(1), this.refund(user))));

        assertAmount("0", link, "remainder");
        assertAmount("-30.00", user.bookings(Map.of()), "expenses");
        assertEquals(link.getInt("id"),
                McpCalls.call(user, "getRefundLink", Map.of("linkId", link.getInt("id"))).getInt("id"));
    }

    @Test
    void updateAndRemoveTheLink() {
        final TestUser user = this.flightsAndRefund();
        final List<Integer> flights = user.bookingIds("Airline");
        final int link = user.linkRefund(flights.get(0), flights.get(1), this.refund(user));

        final JsonPath updated = McpCalls.call(user, "updateRefundLink",
                Map.of("linkId", link, "transactionIds", List.of(flights.get(1), this.refund(user))));
        assertAmount("700.00", updated, "remainder");

        final String removed = McpCalls.call(user, "removeRefundLink", Map.of("linkId", link)).getString("message");
        assertTrue(removed.contains(String.valueOf(link)), removed);
        user.request().when().get("/api/refund-links/" + link).then().statusCode(404);
    }

    @Test
    void errorsAreToolErrors() {
        final TestUser user = this.flightsAndRefund();
        assertEquals("A refund link needs at least one expense and one refund",
                McpCalls.error(user, "linkRefund", Map.of("transactionIds", user.bookingIds("Airline"))));

        final List<Integer> flights = user.bookingIds("Airline");
        final int link = user.linkRefund(flights.get(0), this.refund(user));
        final TestUser other = TestUser.create();
        assertEquals("Refund link not found", McpCalls.error(other, "getRefundLink", Map.of("linkId", link)));
        assertEquals("Refund link not found", McpCalls.error(other, "removeRefundLink", Map.of("linkId", link)));
        assertEquals("Transaction not found",
                McpCalls.error(other, "findRefundCandidates", Map.of("transactionId", flights.get(1))));
    }

    private TestUser flightsAndRefund() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-03-04", "Familie", FAMILY, "1.200,00")
                .booked("2026-03-05", "Airline", AIRLINE, "-700,00")
                .booked("2026-03-06", "Airline", AIRLINE, "-500,00")
                .booked("2026-03-20", "Laden", SHOP, "-30,00"));
        return user;
    }

    private int refund(final TestUser user) {
        return user.bookingIds("Familie").get(0);
    }
}
