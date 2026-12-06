package de.schwabe.finanzminister.common;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import org.junit.jupiter.api.Test;

/**
 * The index page must always be revalidated, otherwise browsers keep loading outdated bundles after an update.
 * Uses the stand-in frontend files from {@code src/test/resources/META-INF/resources}.
 */
@QuarkusTest
@TestSecurity(user = "admin", roles = "admin")
class CacheControlTest {

    @Test
    void indexPageIsRevalidated() {
        given().when().get("/index.html")
                .then().statusCode(200)
                .header("Cache-Control", equalTo("no-cache"));
    }

    @Test
    void contentHashedBundlesStayCacheable() {
        given().when().get("/main-TEST1234.js")
                .then().statusCode(200)
                .header("Cache-Control", containsString("immutable"));
    }

    @Test
    void apiResponsesAreRevalidated() {
        given().when().get("/api/accounts")
                .then().statusCode(200)
                .header("Cache-Control", equalTo("no-cache"));
    }
}
