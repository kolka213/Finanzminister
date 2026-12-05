package de.schwabe.finanzminister.contract;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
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
class ContractResourceTest {

    @Test
    void detectsContractsOnImportAndAllowsRenamingAndHiding() {
        final int account = given().contentType(ContentType.JSON)
                .body(Map.of("name", "Giro Vertragstest", "bankFormat", "SPARKASSE_CSV_CAMT_V2"))
                .when().post("/api/accounts")
                .then().statusCode(201).extract().path("id");
        given().multiPart("file", this.resource("sparkasse-vertraege.csv"))
                .when().post("/api/accounts/" + account + "/import")
                .then().statusCode(200);

        given().when().get("/api/contracts")
                .then().statusCode(200)
                .body("contracts.name", hasItems("Fitness Muster GmbH", "Stadtwerke Muster"))
                .body("contracts.name", not(hasItem("Supermarkt Muster")))
                .body("contracts.find { it.name == 'Fitness Muster GmbH' }.interval", equalTo("MONTHLY"))
                .body("contracts.find { it.name == 'Fitness Muster GmbH' }.monthlyCost", equalTo(33.9f))
                .body("contracts.find { it.name == 'Fitness Muster GmbH' }.bookingCount", equalTo(3))
                .body("contracts.find { it.name == 'Fitness Muster GmbH' }.nextDue", equalTo("2026-12-09"));

        final int contractId = given().when().get("/api/contracts")
                .then().extract().path("contracts.find { it.name == 'Stadtwerke Muster' }.id");

        given().queryParam("contractId", contractId).when().get("/api/bookings")
                .then().statusCode(200).body("totalCount", equalTo(3));

        given().contentType(ContentType.JSON)
                .body(Map.of("name", "Strom", "ignored", true))
                .when().patch("/api/contracts/" + contractId)
                .then().statusCode(200)
                .body("name", equalTo("Strom"))
                .body("ignored", equalTo(true));

        given().when().post("/api/contracts/detect")
                .then().statusCode(200)
                .body("contracts.find { it.id == " + contractId + " }.name", equalTo("Strom"))
                .body("contracts.find { it.id == " + contractId + " }.ignored", equalTo(true));
    }

    private File resource(final String name) {
        try {
            return new File(this.getClass().getResource("/import/" + name).toURI());
        } catch (final URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }
}
