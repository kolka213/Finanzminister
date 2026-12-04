package de.schwabe.finanzminister.dashboard;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.restassured.http.ContentType;
import java.io.File;
import java.net.URISyntaxException;
import java.util.Map;
import org.junit.jupiter.api.Test;

@QuarkusTest
@TestSecurity(user = "admin", roles = "admin")
class DashboardResourceTest {

    @Test
    void summarisesCashflowAndDerivesBalanceHistory() {
        final int account = given().contentType(ContentType.JSON)
                .body(Map.of("name", "Depot Dashboardtest", "bankFormat", "TRADE_REPUBLIC_CSV"))
                .when().post("/api/accounts")
                .then().statusCode(201).extract().path("id");
        given().multiPart("file", this.resource("trade-republic.csv"))
                .when().post("/api/accounts/" + account + "/import")
                .then().statusCode(200);
        given().contentType(ContentType.JSON)
                .body(Map.of("balance", 1000, "balanceDate", "2026-05-31"))
                .when().put("/api/accounts/" + account + "/balance")
                .then().statusCode(200)
                .body("balance", equalTo(1000));

        given().queryParam("from", "2026-01").queryParam("to", "2026-05")
                .when().get("/api/dashboard")
                .then().statusCode(200)
                .body("months.size()", equalTo(5))
                .body("months[0].month", equalTo("2026-01"))
                .body("months[1].income", equalTo(0))
                .body("income", greaterThan(0f))
                .body("categories.name", hasItem("Lebensmittel"))
                .body("balances.size()", equalTo(5))
                .body("balances.find { it.date == '2026-05-31' }.balance", equalTo(1000.0f))
                .body("balances.find { it.date == '2026-04-30' }.balance", equalTo(1080.31f))
                .body("balances.find { it.date == '2026-01-31' }.balance", equalTo(-284.85f));
    }

    @Test
    void rejectsInvalidMonth() {
        given().queryParam("from", "Januar").when().get("/api/dashboard").then().statusCode(400);
    }

    private File resource(final String name) {
        try {
            return new File(this.getClass().getResource("/import/" + name).toURI());
        } catch (final URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }
}
