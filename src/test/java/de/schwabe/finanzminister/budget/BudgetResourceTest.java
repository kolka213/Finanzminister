package de.schwabe.finanzminister.budget;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.restassured.http.ContentType;
import java.io.File;
import java.net.URISyntaxException;
import java.util.Map;
import org.junit.jupiter.api.Test;

@QuarkusTest
@TestSecurity(user = "admin", roles = "admin")
class BudgetResourceTest {

    @Test
    void tracksSpendingAgainstBudget() {
        final int account = given().contentType(ContentType.JSON)
                .body(Map.of("name", "Depot Budgettest", "bankFormat", "TRADE_REPUBLIC_CSV"))
                .when().post("/api/accounts")
                .then().statusCode(201).extract().path("id");
        given().multiPart("file", this.resource("trade-republic.csv"))
                .when().post("/api/accounts/" + account + "/import")
                .then().statusCode(200);

        final int groceries = this.categoryId("Lebensmittel");
        final int budgetId = given().contentType(ContentType.JSON)
                .body(Map.of("categoryId", groceries, "monthlyLimit", 100))
                .when().post("/api/budgets")
                .then().statusCode(200).extract().path("id");

        given().contentType(ContentType.JSON)
                .body(Map.of("categoryId", groceries, "monthlyLimit", 50))
                .when().post("/api/budgets")
                .then().statusCode(200).body("id", equalTo(budgetId));

        given().queryParam("month", "2026-05")
                .when().get("/api/budgets")
                .then().statusCode(200)
                .body("month", equalTo("2026-05"))
                .body("budgets.find { it.categoryName == 'Lebensmittel' }.monthlyLimit", equalTo(50.0f))
                .body("budgets.find { it.categoryName == 'Lebensmittel' }.spent", equalTo(23.45f))
                .body("budgets.find { it.categoryName == 'Lebensmittel' }.percent", equalTo(47));

        given().when().delete("/api/budgets/" + budgetId).then().statusCode(204);
    }

    @Test
    void rejectsIncomeCategories() {
        given().contentType(ContentType.JSON)
                .body(Map.of("categoryId", this.categoryId("Vermietung"), "monthlyLimit", 100))
                .when().post("/api/budgets")
                .then().statusCode(400)
                .body("code", equalTo("BUDGET_EXPENSE_CATEGORY_ONLY"));
    }

    private int categoryId(final String name) {
        return given().when().get("/api/categories")
                .then().extract().path("find { it.name == '" + name + "' }.id");
    }

    private File resource(final String name) {
        try {
            return new File(this.getClass().getResource("/import/" + name).toURI());
        } catch (final URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }
}
