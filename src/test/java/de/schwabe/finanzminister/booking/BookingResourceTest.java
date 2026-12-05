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
