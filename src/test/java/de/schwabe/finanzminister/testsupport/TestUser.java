package de.schwabe.finanzminister.testsupport;

import static io.restassured.RestAssured.given;

import io.quarkiverse.mcp.server.test.McpAssured;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.specification.RequestSpecification;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.ConfigProvider;

/**
 * A fresh user with real HTTP Basic login. Backend tests share one database, so calculations are checked
 * for a user of their own: only the bookings of that test count.
 */
public final class TestUser {

    private final String username;
    private final String password;

    private TestUser(final String username, final String password) {
        this.username = username;
        this.password = password;
    }

    public static TestUser create() {
        final String username = "calc-" + UUID.randomUUID().toString().substring(0, 8);
        final String password = UUID.randomUUID().toString();
        given().auth().preemptive().basic("admin",
                        ConfigProvider.getConfig().getValue("finanzminister.admin.password", String.class))
                .contentType(ContentType.JSON)
                .body(Map.of("username", username, "password", password, "admin", false))
                .when().post("/api/users")
                .then().statusCode(201);
        return new TestUser(username, password);
    }

    public String username() {
        return this.username;
    }

    /**
     * MCP client over Streamable HTTP, logged in as this user.
     */
    public McpAssured.McpStreamableTestClient mcp() {
        return McpAssured.newStreamableClient()
                .setBasicAuth(this.username, this.password)
                .build()
                .connect();
    }

    public RequestSpecification request() {
        return given().auth().preemptive().basic(this.username, this.password);
    }

    public int createAccount(final String name, final String iban) {
        return this.request().contentType(ContentType.JSON)
                .body(Map.of("name", name, "iban", iban, "bankFormat", "SPARKASSE_CSV_CAMT_V2"))
                .when().post("/api/accounts")
                .then().statusCode(201).extract().path("id");
    }

    public void deleteAccount(final int accountId) {
        this.request().when().delete("/api/accounts/" + accountId).then().statusCode(204);
    }

    public JsonPath importCsv(final int accountId, final SparkasseCsv csv) {
        return this.request().multiPart("file", "umsaetze.csv", csv.bytes())
                .when().post("/api/accounts/" + accountId + "/import")
                .then().statusCode(200).extract().jsonPath();
    }

    public int categoryId(final String code) {
        return this.request().when().get("/api/categories")
                .then().statusCode(200)
                .extract().path("find { it.code == '" + code + "' }.id");
    }

    /**
     * Booking list with its totals; the parameters are the query parameters of {@code GET /api/bookings}.
     */
    public JsonPath bookings(final Map<String, ?> params) {
        return this.request().queryParams(params).when().get("/api/bookings")
                .then().statusCode(200).extract().jsonPath();
    }

    public int bookingId(final int accountId, final String counterpartyName) {
        return this.bookings(Map.of("accountId", accountId, "search", counterpartyName, "size", 1))
                .getInt("items[0].id");
    }

    /**
     * Sets the category by hand, as in the UI, without creating a rule.
     */
    public void assignCategory(final int bookingId, final Integer categoryId) {
        final Map<String, Object> body = new HashMap<>();
        body.put("categoryId", categoryId);
        body.put("createRule", false);
        this.request().contentType(ContentType.JSON).body(body)
                .when().put("/api/bookings/" + bookingId + "/category")
                .then().statusCode(200);
    }

    public void setBalance(final int accountId, final String balance, final String balanceDate) {
        this.request().contentType(ContentType.JSON)
                .body(Map.of("balance", new BigDecimal(balance), "balanceDate", balanceDate))
                .when().put("/api/accounts/" + accountId + "/balance")
                .then().statusCode(200);
    }

    public void excludeFromNetWorth(final int accountId, final boolean excluded) {
        this.request().contentType(ContentType.JSON)
                .body(Map.of("excluded", excluded))
                .when().put("/api/accounts/" + accountId + "/net-worth-exclusion")
                .then().statusCode(200);
    }

    public JsonPath netWorth(final String fromMonth, final String toMonth) {
        return this.request().queryParam("from", fromMonth).queryParam("to", toMonth)
                .when().get("/api/portfolio/net-worth")
                .then().statusCode(200).extract().jsonPath();
    }

    public JsonPath forecast(final int months) {
        return this.request().queryParam("months", months)
                .when().get("/api/forecast")
                .then().statusCode(200).extract().jsonPath();
    }

    public JsonPath dashboard(final String fromMonth, final String toMonth) {
        return this.request().queryParam("from", fromMonth).queryParam("to", toMonth)
                .when().get("/api/dashboard")
                .then().statusCode(200).extract().jsonPath();
    }

    public void saveBudget(final String categoryCode, final String monthlyLimit) {
        this.request().contentType(ContentType.JSON)
                .body(Map.of("categoryId", this.categoryId(categoryCode),
                        "monthlyLimit", new BigDecimal(monthlyLimit)))
                .when().post("/api/budgets")
                .then().statusCode(200);
    }

    public JsonPath budgets(final String month) {
        return this.request().queryParam("month", month)
                .when().get("/api/budgets")
                .then().statusCode(200).extract().jsonPath();
    }

    /**
     * Links expenses and refunds, as "Refund for ..." in the UI.
     *
     * @return id of the new refund link
     */
    public int linkRefund(final Integer... bookingIds) {
        return this.request().contentType(ContentType.JSON)
                .body(Map.of("bookingIds", List.of(bookingIds)))
                .when().post("/api/refund-links")
                .then().statusCode(201).extract().path("id");
    }

    public JsonPath updateRefundLink(final int linkId, final Integer... bookingIds) {
        return this.request().contentType(ContentType.JSON)
                .body(Map.of("bookingIds", List.of(bookingIds)))
                .when().put("/api/refund-links/" + linkId)
                .then().statusCode(200).extract().jsonPath();
    }

    public void deleteRefundLink(final int linkId) {
        this.request().when().delete("/api/refund-links/" + linkId).then().statusCode(204);
    }

    public JsonPath refundLink(final int linkId) {
        return this.request().when().get("/api/refund-links/" + linkId)
                .then().statusCode(200).extract().jsonPath();
    }

    public JsonPath refundCandidates(final int bookingId) {
        return this.request().when().get("/api/refund-links/candidates/" + bookingId)
                .then().statusCode(200).extract().jsonPath();
    }

    /**
     * Ids of the user's bookings with this counterparty, oldest first.
     */
    public List<Integer> bookingIds(final String counterpartyName) {
        final List<Integer> ids = new ArrayList<>(this.bookings(Map.of("search", counterpartyName,
                "size", 500)).getList("items.id", Integer.class));
        Collections.reverse(ids);
        return ids;
    }
}
