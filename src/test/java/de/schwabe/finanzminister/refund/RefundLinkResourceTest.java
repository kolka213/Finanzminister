package de.schwabe.finanzminister.refund;

import static de.schwabe.finanzminister.testsupport.Amounts.assertAmount;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import de.schwabe.finanzminister.testsupport.SparkasseCsv;
import de.schwabe.finanzminister.testsupport.TestUser;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Creating, changing and removing refund links, their validation, the suggested matches and how links follow
 * imports and deleted accounts. The effect on the totals is covered by the calculation tests.
 */
@QuarkusTest
class RefundLinkResourceTest {

    private static final String GIRO = "DE11100000000000000001";
    private static final String CARD = "DE22100000000000000002";
    private static final String AIRLINE = "DE33100000000000000003";
    private static final String FAMILY = "DE44100000000000000004";
    private static final String SHOP = "DE66100000000000000006";

    @Test
    void createReturnsTheLinkWithNettedAmounts() {
        final TestUser user = this.flightsAndRefund("1.000,00");
        final List<Integer> flights = user.bookingIds("Airline");
        final int refund = user.bookingId(this.giro(user), "Familie");

        final int link = user.linkRefund(flights.get(0), flights.get(1), refund);

        final JsonPath json = user.refundLink(link);
        assertEquals(3, json.getList("bookings").size());
        assertAmount("1200.00", json, "expenses");
        assertAmount("1000.00", json, "refunds");
        assertAmount("1000.00", json, "netted");
        assertAmount("-200.00", json, "remainder");
        // Oldest first: the refund came before the flights, the second flight keeps the remainder.
        assertEquals(refund, json.getInt("bookings[0].id"));
        assertAmount("1000.00", json, "bookings[0].nettedAmount");
        assertAmount("0", json, "bookings[0].countedAmount");
        assertAmount("-200.00", json, "bookings[2].countedAmount");
        assertEquals(link, json.getInt("bookings[0].refundLinkId"));
    }

    @Test
    void bookingListShowsTheLinkOnEachBooking() {
        final TestUser user = this.flightsAndRefund("1.200,00");
        final List<Integer> flights = user.bookingIds("Airline");
        final int refund = user.bookingId(this.giro(user), "Familie");
        final int link = user.linkRefund(flights.get(0), flights.get(1), refund);

        final JsonPath list = user.bookings(Map.of());
        assertEquals(List.of(link, link, link), list.getList("items.findAll { it.refundLinkId != null }.refundLinkId"));
        assertAmount("0", list, "items.find { it.counterpartyName == 'Laden' }.nettedAmount");
        assertAmount("-30.00", list, "items.find { it.counterpartyName == 'Laden' }.countedAmount");
        assertNull(list.get("items.find { it.counterpartyName == 'Laden' }.refundLinkId"));
    }

    @Test
    void linkNeedsAnExpenseAndARefund() {
        final TestUser user = this.flightsAndRefund("1.000,00");
        final List<Integer> flights = user.bookingIds("Airline");

        user.request().contentType(ContentType.JSON)
                .body(Map.of("bookingIds", flights))
                .when().post("/api/refund-links")
                .then().statusCode(400)
                .body("code", equalTo("REFUND_LINK_NEEDS_BOTH_SIDES"));
        user.request().contentType(ContentType.JSON)
                .body(Map.of("bookingIds", List.of(flights.get(0))))
                .when().post("/api/refund-links")
                .then().statusCode(400);
    }

    @Test
    void transfersBetweenOwnAccountsCannotBeLinked() {
        final TestUser user = this.flightsAndRefund("1.000,00");
        final int giro = this.giro(user);
        user.importCsv(giro, new SparkasseCsv(GIRO).booked("2026-03-07", "Eigene Karte", CARD, "300,00"));
        user.createAccount("Karte", CARD);

        user.request().contentType(ContentType.JSON)
                .body(Map.of("bookingIds", List.of(user.bookingIds("Airline").get(0),
                        user.bookingId(giro, "Eigene Karte"))))
                .when().post("/api/refund-links")
                .then().statusCode(400)
                .body("code", equalTo("REFUND_LINK_TRANSFER"));
    }

    @Test
    void bookingCanOnlyBelongToOneLink() {
        final TestUser user = this.flightsAndRefund("1.000,00");
        final List<Integer> flights = user.bookingIds("Airline");
        final int refund = user.bookingId(this.giro(user), "Familie");
        user.linkRefund(flights.get(0), refund);

        user.request().contentType(ContentType.JSON)
                .body(Map.of("bookingIds", List.of(flights.get(1), refund)))
                .when().post("/api/refund-links")
                .then().statusCode(409)
                .body("code", equalTo("REFUND_BOOKING_ALREADY_LINKED"));
    }

    @Test
    void otherUsersCannotSeeOrUseLinksAndBookings() {
        final TestUser owner = this.flightsAndRefund("1.000,00");
        final List<Integer> flights = owner.bookingIds("Airline");
        final int refund = owner.bookingId(this.giro(owner), "Familie");
        final int link = owner.linkRefund(flights.get(0), refund);

        final TestUser other = TestUser.create();
        other.request().when().get("/api/refund-links/" + link).then().statusCode(404);
        other.request().when().delete("/api/refund-links/" + link).then().statusCode(404);
        other.request().contentType(ContentType.JSON)
                .body(Map.of("bookingIds", List.of(flights.get(1), refund)))
                .when().post("/api/refund-links")
                .then().statusCode(404);
        other.request().when().get("/api/refund-links/candidates/" + refund)
                .then().statusCode(404);
    }

    @Test
    void updateReplacesTheBookingsAndDeleteUnlinksAll() {
        final TestUser user = this.flightsAndRefund("1.200,00");
        final List<Integer> flights = user.bookingIds("Airline");
        final int refund = user.bookingId(this.giro(user), "Familie");
        final int link = user.linkRefund(flights.get(0), refund);
        assertAmount("-530.00", user.bookings(Map.of()), "expenses");
        assertAmount("500.00", user.bookings(Map.of()), "income");

        final JsonPath updated = user.updateRefundLink(link, flights.get(1), refund);
        assertEquals(2, updated.getList("bookings").size());
        assertAmount("500.00", updated, "expenses");
        // The first flight counts fully again, the refund covers the second one and keeps 700 as income.
        assertAmount("-730.00", user.bookings(Map.of()), "expenses");
        assertAmount("700.00", user.bookings(Map.of()), "income");

        user.deleteRefundLink(link);
        final JsonPath after = user.bookings(Map.of());
        assertAmount("-1230.00", after, "expenses");
        assertAmount("1200.00", after, "income");
        assertEquals(List.of(), after.getList("items.findAll { it.refundLinkId != null }"));
        user.request().when().get("/api/refund-links/" + link).then().statusCode(404);
    }

    @Test
    void candidatesSuggestTheExactMatchFirst() {
        final TestUser user = this.flightsAndRefund("1.200,00");
        final List<Integer> flights = user.bookingIds("Airline");
        final int refund = user.bookingId(this.giro(user), "Familie");

        final JsonPath candidates = user.refundCandidates(refund);
        assertEquals(flights, candidates.getList("suggestedBookingIds", Integer.class).stream().sorted().toList());
        assertEquals(flights, candidates.getList("candidates.id", Integer.class).subList(0, 2).stream()
                .sorted().toList());
        assertEquals(3, candidates.getList("candidates").size());

        // From a flight: the refund plus the other flight.
        final JsonPath fromFlight = user.refundCandidates(flights.get(0));
        assertEquals(List.of(flights.get(1), refund).stream().sorted().toList(),
                fromFlight.getList("suggestedBookingIds", Integer.class).stream().sorted().toList());
    }

    @Test
    void candidatesLeaveOutLinkedBookingsTransfersAndDistantDates() {
        final TestUser user = this.flightsAndRefund("1.200,00");
        final int giro = this.giro(user);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-01-01", "Laden Frueher", SHOP, "-12,00")
                .booked("2026-03-10", "Eigene Karte", CARD, "-50,00"));
        user.createAccount("Karte", CARD);
        final List<Integer> flights = user.bookingIds("Airline");
        user.linkRefund(flights.get(0), user.bookingId(giro, "Familie"));

        // Laden on the 20th: the linked flight and refund, the transfer and the shop 78 days earlier drop out.
        final JsonPath candidates = user.refundCandidates(user.bookingId(giro, "Laden"));
        assertEquals(List.of(flights.get(1)), candidates.getList("candidates.id", Integer.class));
        assertEquals(List.of(), candidates.getList("suggestedBookingIds"));
    }

    @Test
    void replacedPendingBookingDropsOutOfItsLink() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-03-01", "Airline", AIRLINE, "-100,00")
                .pending("2026-03-02", "Familie", FAMILY, "100,00"));
        final int link = user.linkRefund(user.bookingId(giro, "Airline"), user.bookingId(giro, "Familie"));
        assertAmount("0", user.bookings(Map.of()), "expenses");

        // The pending refund is replaced by its booked version, which is not linked yet.
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-03-01", "Airline", AIRLINE, "-100,00")
                .booked("2026-03-02", "Familie", FAMILY, "100,00"));

        final JsonPath after = user.bookings(Map.of());
        assertAmount("-100.00", after, "expenses");
        assertAmount("100.00", after, "income");
        assertEquals(List.of(), after.getList("items.findAll { it.refundLinkId != null }"));
        user.request().when().get("/api/refund-links/" + link).then().statusCode(404);

        user.linkRefund(user.bookingId(giro, "Airline"), user.bookingId(giro, "Familie"));
        assertAmount("0", user.bookings(Map.of()), "expenses");
    }

    @Test
    void deletingTheAccountOfOneSideRemovesTheLink() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        final int card = user.createAccount("Karte", CARD);
        user.importCsv(card, new SparkasseCsv(CARD)
                .booked("2026-03-01", "Airline", AIRLINE, "-100,00")
                .booked("2026-03-03", "Airline", AIRLINE, "-50,00"));
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-03-02", "Familie", FAMILY, "120,00"));
        final List<Integer> flights = user.bookingIds("Airline");
        final int link = user.linkRefund(flights.get(0), flights.get(1), user.bookingId(giro, "Familie"));
        assertAmount("-30.00", user.bookings(Map.of()), "expenses");

        user.deleteAccount(giro);

        final JsonPath after = user.bookings(Map.of());
        assertAmount("-150.00", after, "expenses");
        assertEquals(List.of(), after.getList("items.findAll { it.refundLinkId != null }"));
        user.request().when().get("/api/refund-links/" + link).then().statusCode(404);
    }

    @Test
    void deletingAnAccountRecalculatesTheRemainingSides() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        final int card = user.createAccount("Karte", CARD);
        user.importCsv(card, new SparkasseCsv(CARD).booked("2026-03-01", "Airline", AIRLINE, "-100,00"));
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-03-01", "Airline", AIRLINE, "-50,00")
                .booked("2026-03-02", "Familie", FAMILY, "120,00"));
        final List<Integer> flights = user.bookingIds("Airline");
        final int link = user.linkRefund(flights.get(0), flights.get(1), user.bookingId(giro, "Familie"));

        user.deleteAccount(card);

        final JsonPath json = user.refundLink(link);
        assertAmount("50.00", json, "netted");
        assertAmount("70.00", user.bookings(Map.of()), "income");
        assertAmount("0", user.bookings(Map.of()), "expenses");
    }

    /**
     * Giro in March 2026: two flights (-700.00 on the 5th, -500.00 on the 6th), a family transfer on the 4th with
     * the given amount and a shop payment of -30.00 on the 20th.
     */
    private TestUser flightsAndRefund(final String refund) {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-03-04", "Familie", FAMILY, refund)
                .booked("2026-03-05", "Airline", AIRLINE, "-700,00")
                .booked("2026-03-06", "Airline", AIRLINE, "-500,00")
                .booked("2026-03-20", "Laden", SHOP, "-30,00"));
        return user;
    }

    private int giro(final TestUser user) {
        return user.request().when().get("/api/accounts")
                .then().statusCode(200).extract().path("find { it.name == 'Giro' }.id");
    }
}
