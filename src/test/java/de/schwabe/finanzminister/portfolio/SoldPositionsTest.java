package de.schwabe.finanzminister.portfolio;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;

import de.schwabe.finanzminister.booking.Booking;
import de.schwabe.finanzminister.booking.BookingRepository;
import de.schwabe.finanzminister.testsupport.TestUser;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.RoundingMode;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Sold positions must disappear from the portfolio: full sales of fractional savings plan shares, sales of
 * shares bought before the export window and sales listed before their purchase on the same day. Runs as a
 * fresh user, so only these trades count.
 */
@QuarkusTest
class SoldPositionsTest {

    private static final String FIXTURE = "/import/trade-republic-sold-out.csv";

    @Inject
    BookingRepository bookingRepository;

    @Test
    void soldPositionsAreNotListed() {
        final TestUser user = TestUser.create();
        final int account = this.createBrokerAccount(user);
        this.importFixture(user, account);

        this.assertOnlyOpenPositions(user);
    }

    @Test
    void reimportCorrectsQuantitiesRoundedByOlderVersions() {
        final TestUser user = TestUser.create();
        final int account = this.createBrokerAccount(user);
        this.importFixture(user, account);
        this.roundQuantitiesToCents(account);

        // Rounded to cents, the savings plan shares add up to 1.03 while 1.02 were sold.
        user.request().when().get("/api/portfolio")
                .then().statusCode(200)
                .body("holdings.isin", contains("DE0HELDSTK03", "IE0RBUYETF04", "IE0SOLDETF01"));

        this.importFixture(user, account);

        this.assertOnlyOpenPositions(user);
    }

    private void assertOnlyOpenPositions(final TestUser user) {
        user.request().when().get("/api/portfolio")
                .then().statusCode(200)
                .body("holdings.isin", contains("DE0HELDSTK03", "IE0RBUYETF04"))
                .body("holdings[0].quantity", equalTo(2.0f))
                .body("holdings[0].netInvested", equalTo(72.0f))
                .body("holdings[0].value", equalTo(100.0f))
                .body("holdings[1].quantity", equalTo(1.0f))
                .body("holdings[1].netInvested", equalTo(55.0f))
                .body("holdings[1].value", equalTo(55.0f))
                .body("value", equalTo(155.0f))
                .body("netInvested", equalTo(127.0f))
                .body("gain", equalTo(28.0f));
    }

    private int createBrokerAccount(final TestUser user) {
        return user.request().contentType(ContentType.JSON)
                .body(Map.of("name", "Broker", "bankFormat", "TRADE_REPUBLIC_CSV"))
                .when().post("/api/accounts")
                .then().statusCode(201).extract().path("id");
    }

    private void importFixture(final TestUser user, final int account) {
        user.request().multiPart("file", "trades.csv", this.fixture())
                .when().post("/api/accounts/" + account + "/import")
                .then().statusCode(200);
    }

    /**
     * Stores the quantities as older versions did: rounded to cents.
     */
    private void roundQuantitiesToCents(final int account) {
        QuarkusTransaction.requiringNew().run(() -> this.bookingRepository.list("account.id", (long) account)
                .forEach((final Booking booking) -> booking.getSecurityIsin().ifPresent(isin -> booking
                        .setSecurityTrade(isin, booking.getSecurityName().orElse(isin),
                                booking.getSecurityQuantity().orElseThrow().setScale(2, RoundingMode.HALF_UP),
                                booking.getSecurityUnitPrice().orElse(null)))));
    }

    private byte[] fixture() {
        try (InputStream input = this.getClass().getResourceAsStream(FIXTURE)) {
            return input.readAllBytes();
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
