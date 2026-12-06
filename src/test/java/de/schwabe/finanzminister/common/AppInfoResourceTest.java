package de.schwabe.finanzminister.common;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.matchesPattern;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Test;

@QuarkusTest
class AppInfoResourceTest {

    @Test
    @TestSecurity(user = "admin", roles = "admin")
    void returnsProjectVersion() {
        final String expected = ConfigProvider.getConfig()
                .getValue("quarkus.application.version", String.class);
        given()
                .when().get("/api/info")
                .then()
                .statusCode(200)
                .body("version", equalTo(expected))
                .body("version", matchesPattern("\\d+\\.\\d+\\.\\d+.*"));
    }

    @Test
    void requiresLogin() {
        given()
                .when().get("/api/info")
                .then()
                .statusCode(401);
    }
}
