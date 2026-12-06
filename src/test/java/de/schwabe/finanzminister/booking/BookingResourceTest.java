package de.schwabe.finanzminister.booking;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.restassured.http.ContentType;
import java.io.File;
import java.net.URISyntaxException;
import java.util.Map;
import org.junit.jupiter.api.Test;

@QuarkusTest
@TestSecurity(user = "admin", roles = "admin")
class BookingResourceTest {

    @Test
    void manualCategoryCreatesRuleForSimilarBookings() {
        final int account = given().contentType(ContentType.JSON)
                .body(Map.of("name", "Giro Regeltest", "bankFormat", "SPARKASSE_CSV_CAMT_V2"))
                .when().post("/api/accounts")
                .then().statusCode(201).extract().path("id");
        this.importFile(account, "sparkasse-camt-v2.csv");
        this.importFile(account, "sparkasse-camt-v2-update.csv");

        final int rentalCategory = given().when().get("/api/categories")
                .then().statusCode(200)
                .extract().path("find { it.name == 'Vermietung' }.id");
        final int bookingId = given().queryParam("accountId", account).queryParam("search", "ferienhaus")
                .when().get("/api/bookings")
                .then().statusCode(200)
                .body("totalCount", equalTo(2))
                .body("income", equalTo(1070.0f))
                .extract().path("items[0].id");

        given().contentType(ContentType.JSON)
                .body(Map.of("categoryId", rentalCategory, "createRule", true))
                .when().put("/api/bookings/" + bookingId + "/category")
                .then().statusCode(200)
                .body("booking.categoryName", equalTo("Vermietung"))
                .body("booking.categoryManual", equalTo(true))
                .body("rule.field", equalTo("COUNTERPARTY_NAME"))
                .body("rule.pattern", equalTo("Ferienhaus Muster GbR"))
                .body("recategorized", greaterThanOrEqualTo(1));

        given().queryParam("accountId", account).queryParam("categoryId", rentalCategory)
                .when().get("/api/bookings")
                .then().statusCode(200)
                .body("totalCount", equalTo(2))
                .body("items.categoryName", everyItem(equalTo("Vermietung")));
    }

    @Test
    void filtersUncategorizedAndDateRange() {
        given().queryParam("uncategorized", true).queryParam("from", "2026-11-01").queryParam("to", "2026-11-30")
                .when().get("/api/bookings")
                .then().statusCode(200)
                .body("items.categoryId", everyItem(equalTo(null)));
    }

    @Test
    void totalsLeaveOutTransfersBetweenOwnAccounts() {
        final int giro = this.createAccount("Giro Summen", "DE11100000000000000001");
        this.importFile(giro, "sparkasse-transfers.csv");

        // The savings account does not exist yet; only the Trade Republic savings plan counts as a transfer.
        given().queryParam("accountId", giro)
                .when().get("/api/bookings")
                .then().statusCode(200)
                .body("totalCount", equalTo(4))
                .body("income", equalTo(3000.0f))
                .body("expenses", equalTo(-1500.0f));

        // Adding the own savings account turns the earlier payment to it into a transfer.
        this.createAccount("Tagesgeld Summen", "DE22100000000000000002");
        given().queryParam("accountId", giro)
                .when().get("/api/bookings")
                .then().statusCode(200)
                .body("totalCount", equalTo(4))
                .body("income", equalTo(3000.0f))
                .body("expenses", equalTo(-1000.0f));

        // An explicit category filter sums up exactly that category, transfers included.
        final int transferCategory = given().when().get("/api/categories")
                .then().statusCode(200)
                .extract().path("find { it.code == 'TRANSFERS' }.id");
        given().queryParam("accountId", giro).queryParam("categoryId", transferCategory)
                .when().get("/api/bookings")
                .then().statusCode(200)
                .body("totalCount", equalTo(2))
                .body("expenses", equalTo(-600.0f));
    }

    private int createAccount(final String name, final String iban) {
        return given().contentType(ContentType.JSON)
                .body(Map.of("name", name, "iban", iban, "bankFormat", "SPARKASSE_CSV_CAMT_V2"))
                .when().post("/api/accounts")
                .then().statusCode(201).extract().path("id");
    }

    private void importFile(final int accountId, final String file) {
        given().multiPart("file", this.resource(file))
                .when().post("/api/accounts/" + accountId + "/import")
                .then().statusCode(200);
    }

    private File resource(final String name) {
        try {
            return new File(this.getClass().getResource("/import/" + name).toURI());
        } catch (final URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }
}
