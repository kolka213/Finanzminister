package de.schwabe.finanzminister.user;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Test;

/**
 * Uses real HTTP Basic logins. The initial admin gets its password from {@code %test.finanzminister.admin.password}.
 */
@QuarkusTest
class UserResourceTest {

    /** Test passwords are generated so that no credentials are written in the source. */
    private static final String PASSWORD = randomPassword();
    private static final String OTHER_PASSWORD = randomPassword();

    @Test
    void requiresLoginExceptForHealth() {
        given().when().get("/api/accounts")
                .then()
                .statusCode(401)
                .header("WWW-Authenticate", containsString("realm=\"Finanzminister\""));
        given().auth().preemptive().basic("admin", randomPassword()).when().get("/api/accounts")
                .then().statusCode(401);
        given().when().get("/q/health").then().statusCode(200);
    }

    @Test
    void locksOutPasswordGuessing() {
        final String username = this.uniqueName("guess");
        this.createUser(username, PASSWORD, false);
        final int maxFailures = ConfigProvider.getConfig()
                .getOptionalValue("finanzminister.login.max-failures", Integer.class)
                .orElse(10);

        for (int attempt = 0; attempt < maxFailures; attempt++) {
            this.as(username, randomPassword()).when().get("/api/me").then().statusCode(401);
        }
        // Locked even with the right password, without checking it.
        this.as(username, PASSWORD).when().get("/api/me")
                .then()
                .statusCode(429)
                .header("Retry-After", not(equalTo("0")));
        // Other users are not affected.
        this.admin().when().get("/api/me").then().statusCode(200);
    }

    @Test
    void rejectsChangesFromOtherSites() {
        this.admin().header("Origin", "https://evil.example").contentType(ContentType.JSON)
                .body("{\"name\": \"Fremd\", \"bankFormat\": \"MANUAL\"}")
                .when().post("/api/accounts")
                .then().statusCode(403);
        this.admin().header("Sec-Fetch-Site", "cross-site").contentType(ContentType.JSON)
                .body("{\"name\": \"Fremd\", \"bankFormat\": \"MANUAL\"}")
                .when().post("/api/accounts")
                .then().statusCode(403);
        // Behind a reverse proxy the Host differs from the Origin; Sec-Fetch-Site decides.
        this.admin().header("Origin", "https://finanzen.example").header("Sec-Fetch-Site", "same-origin")
                .contentType(ContentType.JSON)
                .body("{\"name\": \"Eigen\", \"bankFormat\": \"MANUAL\"}")
                .when().post("/api/accounts")
                .then().statusCode(201);
    }

    @Test
    void adminManagesUsers() {
        final String username = this.uniqueName("anna");
        final Integer id = this.createUser(username, PASSWORD, false);

        this.admin().when().get("/api/users").then().statusCode(200).body("username", hasItem(username));
        this.as(username, PASSWORD).when().get("/api/me")
                .then()
                .statusCode(200)
                .body("username", equalTo(username))
                .body("admin", equalTo(false));

        this.admin().contentType(ContentType.JSON).body(this.userJson(username, OTHER_PASSWORD, false))
                .when().post("/api/users")
                .then().statusCode(409).body("code", equalTo("USERNAME_EXISTS"));

        this.admin().contentType(ContentType.JSON).body(Map.of("password", OTHER_PASSWORD))
                .when().put("/api/users/" + id + "/password").then().statusCode(204);
        this.as(username, OTHER_PASSWORD).when().get("/api/me").then().statusCode(200);

        // Deleting a user also deletes their accounts, bookings and detected contracts.
        final Integer account = this.as(username, OTHER_PASSWORD).contentType(ContentType.JSON)
                .body("{\"name\": \"Giro\", \"bankFormat\": \"SPARKASSE_CSV_CAMT_V2\"}")
                .when().post("/api/accounts")
                .then().statusCode(201).extract().path("id");
        this.as(username, OTHER_PASSWORD)
                .multiPart("file", "vertraege.csv", this.getClass().getResourceAsStream("/import/sparkasse-vertraege.csv"))
                .when().post("/api/accounts/" + account + "/import")
                .then().statusCode(200);
        this.as(username, OTHER_PASSWORD).when().get("/api/contracts")
                .then().statusCode(200).body("contracts.size()", greaterThan(0));

        this.admin().when().delete("/api/users/" + id).then().statusCode(204);
        this.as(username, OTHER_PASSWORD).when().get("/api/me").then().statusCode(401);
    }

    @Test
    void normalUserCannotManageUsers() {
        final String username = this.uniqueName("bob");
        this.createUser(username, PASSWORD, false);
        this.as(username, PASSWORD).when().get("/api/users").then().statusCode(403);
        this.as(username, PASSWORD).contentType(ContentType.JSON)
                .body(this.userJson("mallory", PASSWORD, true))
                .when().post("/api/users").then().statusCode(403);
    }

    @Test
    void adminCannotDeleteThemselves() {
        final Integer adminId = this.admin().when().get("/api/me").then().statusCode(200).extract().path("id");
        this.admin().when().delete("/api/users/" + adminId)
                .then().statusCode(400).body("code", equalTo("USER_DELETE_SELF"));
    }

    @Test
    void changesOwnPassword() {
        final String username = this.uniqueName("carla");
        this.createUser(username, PASSWORD, false);
        this.as(username, PASSWORD).contentType(ContentType.JSON)
                .body(Map.of("currentPassword", randomPassword(), "newPassword", OTHER_PASSWORD))
                .when().put("/api/me/password")
                .then().statusCode(400).body("code", equalTo("WRONG_PASSWORD"));
        this.as(username, PASSWORD).contentType(ContentType.JSON)
                .body(Map.of("currentPassword", PASSWORD, "newPassword", OTHER_PASSWORD))
                .when().put("/api/me/password").then().statusCode(204);
        this.as(username, OTHER_PASSWORD).when().get("/api/me").then().statusCode(200);
        this.as(username, PASSWORD).when().get("/api/me").then().statusCode(401);
    }

    @Test
    void usersOnlySeeTheirOwnData() {
        final String username = this.uniqueName("dora");
        this.createUser(username, PASSWORD, false);
        // Random IBAN, because the tests share one database.
        final String iban = "DE" + String.format("%020d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 100_000_000_000_000_000L);
        final Integer adminAccount = this.admin().contentType(ContentType.JSON)
                .body("{\"name\": \"Admin-Giro\", \"iban\": \"" + iban + "\", \"bankFormat\": \"SPARKASSE_CSV_CAMT_V2\"}")
                .when().post("/api/accounts")
                .then().statusCode(201).extract().path("id");
        this.admin().multiPart("file", "umsaetze.csv", this.getClass().getResourceAsStream("/import/sparkasse-camt-v2.csv"))
                .when().post("/api/accounts/" + adminAccount + "/import")
                .then().statusCode(200);

        final RequestSpecification dora = this.as(username, PASSWORD);
        dora.when().get("/api/accounts").then().statusCode(200).body("id", not(hasItem(adminAccount)));
        this.as(username, PASSWORD).when().get("/api/accounts/" + adminAccount).then().statusCode(404);
        this.as(username, PASSWORD).when().delete("/api/accounts/" + adminAccount).then().statusCode(404);
        this.as(username, PASSWORD)
                .multiPart("file", "umsaetze.csv", this.getClass().getResourceAsStream("/import/sparkasse-camt-v2.csv"))
                .when().post("/api/accounts/" + adminAccount + "/import")
                .then().statusCode(404);
        this.as(username, PASSWORD).when().get("/api/bookings?accountId=" + adminAccount)
                .then().statusCode(200).body("totalCount", equalTo(0));
        this.as(username, PASSWORD).when().get("/api/bookings")
                .then().statusCode(200).body("totalCount", equalTo(0));
        this.as(username, PASSWORD).when().get("/api/contracts")
                .then().statusCode(200).body("contracts.size()", equalTo(0));

        final List<Integer> adminBookings = this.admin().when().get("/api/bookings?accountId=" + adminAccount)
                .then().statusCode(200).extract().path("items.id");
        this.as(username, PASSWORD).contentType(ContentType.JSON).body("{\"categoryId\": null, \"createRule\": false}")
                .when().put("/api/bookings/" + adminBookings.getFirst() + "/category")
                .then().statusCode(404);

        // The same IBAN can be added by another user, e.g. for a joint account.
        this.as(username, PASSWORD).contentType(ContentType.JSON)
                .body("{\"name\": \"Gemeinschaftskonto\", \"iban\": \"" + iban + "\", \"bankFormat\": \"SPARKASSE_CSV_CAMT_V2\"}")
                .when().post("/api/accounts")
                .then().statusCode(201);
    }

    @Test
    void onlyAdminDeletesDefaultRules() {
        final String username = this.uniqueName("emil");
        this.createUser(username, PASSWORD, false);
        final List<Integer> shared = this.as(username, PASSWORD).when().get("/api/rules")
                .then().statusCode(200).extract().path("findAll { it.shared }.id");
        this.as(username, PASSWORD).when().delete("/api/rules/" + shared.getFirst())
                .then().statusCode(403).body("code", equalTo("RULE_DEFAULT_READ_ONLY"));
        this.as(username, PASSWORD).when().delete("/api/rules/999999")
                .then().statusCode(404);
    }

    private Integer createUser(final String username, final String password, final boolean admin) {
        return this.admin().contentType(ContentType.JSON)
                .body(this.userJson(username, password, admin))
                .when().post("/api/users")
                .then().statusCode(201)
                .body("username", equalTo(username))
                .extract().path("id");
    }

    private Map<String, Object> userJson(final String username, final String password, final boolean admin) {
        return Map.of("username", username, "password", password, "admin", admin);
    }

    /** Logs in as the initial admin, whose password the test profile configures. */
    private RequestSpecification admin() {
        return this.as("admin",
                ConfigProvider.getConfig().getValue("finanzminister.admin.password", String.class));
    }

    private RequestSpecification as(final String username, final String password) {
        return given().auth().preemptive().basic(username, password);
    }

    private static String randomPassword() {
        return UUID.randomUUID().toString();
    }

    private String uniqueName(final String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
