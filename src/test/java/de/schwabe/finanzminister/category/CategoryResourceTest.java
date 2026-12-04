package de.schwabe.finanzminister.category;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItems;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import org.junit.jupiter.api.Test;

@QuarkusTest
@TestSecurity(user = "admin", roles = "admin")
class CategoryResourceTest {

    @Test
    void listsDefaultCategories() {
        given()
                .when().get("/api/categories")
                .then()
                .statusCode(200)
                .body("size()", greaterThanOrEqualTo(20))
                .body("name", hasItems("Lebensmittel", "Versicherungen", "Wertpapiere & Sparpläne"))
                .body("find { it.name == 'Lebensmittel' }.code", equalTo("GROCERIES"))
                .body("findAll { it.code != null }.size()", equalTo(22));
    }
}
