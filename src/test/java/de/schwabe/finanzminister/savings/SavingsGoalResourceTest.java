package de.schwabe.finanzminister.savings;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.restassured.http.ContentType;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

@QuarkusTest
@TestSecurity(user = "admin", roles = "admin")
class SavingsGoalResourceTest {

    @Test
    void tracksManualProgressAndMonthlyRate() {
        final String targetDate = LocalDate.now().plusMonths(3).toString();
        final int id = given().contentType(ContentType.JSON)
                .body(Map.of("name", "  Vacation  ", "targetAmount", 1000, "targetDate", targetDate,
                        "savedAmount", 200))
                .when().post("/api/savings-goals")
                .then().statusCode(201)
                .body("name", equalTo("Vacation"))
                .body("currentAmount", equalTo(200))
                .body("remaining", equalTo(800))
                .body("percent", equalTo(20))
                .body("monthlyRate", equalTo(200.0f))
                .body("reached", equalTo(false))
                .extract().path("id");

        given().contentType(ContentType.JSON)
                .body(Map.of("name", "Vacation", "targetAmount", 1000, "savedAmount", 1200))
                .when().put("/api/savings-goals/" + id)
                .then().statusCode(200)
                .body("targetDate", nullValue())
                .body("remaining", equalTo(0))
                .body("percent", equalTo(100))
                .body("monthlyRate", nullValue())
                .body("reached", equalTo(true));

        given().when().get("/api/savings-goals")
                .then().statusCode(200)
                .body("find { it.id == " + id + " }.currentAmount", equalTo(1200.0f));

        given().when().delete("/api/savings-goals/" + id).then().statusCode(204);
        given().when().get("/api/savings-goals").then().body("id", not(hasItem(id)));
        given().when().delete("/api/savings-goals/" + id)
                .then().statusCode(404).body("code", equalTo("SAVINGS_GOAL_NOT_FOUND"));
    }

    @Test
    void usesLinkedAccountBalance() {
        final int account = given().contentType(ContentType.JSON)
                .body(Map.of("name", "Tagesgeld Sparzieltest", "bankFormat", "MANUAL"))
                .when().post("/api/accounts")
                .then().statusCode(201).extract().path("id");
        given().contentType(ContentType.JSON)
                .body(Map.of("balance", 2500, "balanceDate", LocalDate.now().toString()))
                .when().put("/api/accounts/" + account + "/balance")
                .then().statusCode(200);

        final Map<String, Object> body = new HashMap<>();
        body.put("name", "Emergency fund");
        body.put("targetAmount", 10000);
        body.put("accountId", account);
        body.put("targetDate", LocalDate.now().minusDays(1).toString());
        final int id = given().contentType(ContentType.JSON).body(body)
                .when().post("/api/savings-goals")
                .then().statusCode(201)
                .body("accountName", equalTo("Tagesgeld Sparzieltest"))
                .body("currentAmount", equalTo(2500.0f))
                .body("percent", equalTo(25))
                .body("overdue", equalTo(true))
                .body("monthlyRate", nullValue())
                .extract().path("id");

        given().when().delete("/api/accounts/" + account).then().statusCode(204);
        given().when().get("/api/savings-goals")
                .then().body("find { it.id == " + id + " }.accountId", nullValue());
    }

    @Test
    void rejectsUnknownAccountAndInvalidInput() {
        given().contentType(ContentType.JSON)
                .body(Map.of("name", "Car", "targetAmount", 5000, "accountId", 999999))
                .when().post("/api/savings-goals")
                .then().statusCode(404).body("code", equalTo("ACCOUNT_NOT_FOUND"));
        given().contentType(ContentType.JSON)
                .body(Map.of("name", " ", "targetAmount", 0))
                .when().post("/api/savings-goals")
                .then().statusCode(400);
    }
}
