package de.schwabe.finanzminister.mcp;

import de.schwabe.finanzminister.testsupport.TestUser;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * The kill switch turns off only the MCP endpoint.
 */
@QuarkusTest
@TestProfile(McpDisabledTest.Disabled.class)
class McpDisabledTest {

    @Test
    void disabledEndpointAnswers404WhileTheApiStillWorks() {
        final TestUser user = TestUser.create();
        user.request().contentType(ContentType.JSON).accept("application/json, text/event-stream")
                .body("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}")
                .when().post("/mcp")
                .then().statusCode(404);
        user.request().when().get("/api/accounts").then().statusCode(200);
    }

    public static final class Disabled implements QuarkusTestProfile {

        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("finanzminister.mcp.enabled", "false");
        }
    }
}
