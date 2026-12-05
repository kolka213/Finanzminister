package de.schwabe.finanzminister.account;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

@QuarkusTest
@TestSecurity(user = "admin", roles = "admin")
class AccountResourceTest {

    @Test
    void createsAndListsAccount() {
        final Integer id = given()
                .contentType(ContentType.JSON)
                .body("""
                        {"name": "Girokonto", "iban": "DE02 1203 0000 0000 2020 51", "bankFormat": "SPARKASSE_CSV_CAMT_V2"}
                        """)
                .when().post("/api/accounts")
                .then()
                .statusCode(201)
                .body("id", notNullValue())
                .body("iban", equalTo("DE02120300000000202051"))
                .extract().path("id");

        given()
                .when().get("/api/accounts")
                .then()
                .statusCode(200)
                .body("name", hasItem("Girokonto"));

        given()
                .when().get("/api/accounts/" + id)
                .then()
                .statusCode(200)
                .body("bankFormat", equalTo("SPARKASSE_CSV_CAMT_V2"));
    }

    @Test
    void rejectsDuplicateIban() {
        final String body = """
                {"name": "Depot", "iban": "DE89370400440532013000", "bankFormat": "TRADE_REPUBLIC_CSV"}
                """;
        given().contentType(ContentType.JSON).body(body).when().post("/api/accounts").then().statusCode(201);
        given().contentType(ContentType.JSON).body(body).when().post("/api/accounts")
                .then()
                .statusCode(409)
                .body("code", equalTo("ACCOUNT_IBAN_EXISTS"))
                .body("message", equalTo("An account with this IBAN already exists"));
    }

    @Test
    void rejectsInvalidRequest() {
        given()
                .contentType(ContentType.JSON)
                .body("""
                        {"name": "", "iban": "kaputt", "bankFormat": "MANUAL"}
                        """)
                .when().post("/api/accounts")
                .then()
                .statusCode(400);
    }

    @Test
    void returnsNotFoundForUnknownAccount() {
        given().when().get("/api/accounts/999999").then().statusCode(404);
    }
}
