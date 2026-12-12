package de.schwabe.finanzminister.mcp;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.schwabe.finanzminister.testsupport.TestUser;
import io.quarkiverse.mcp.server.test.McpAssured;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

/**
 * Login and cross-site protection of the MCP endpoint, and the tools it offers.
 */
@QuarkusTest
class McpSecurityTest {

    private static final String INITIALIZE = """
            {"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-06-18",
            "capabilities":{},"clientInfo":{"name":"test","version":"1"}}}
            """;

    @Test
    void unauthenticatedRequestIsRejected() {
        given().contentType(ContentType.JSON).accept("application/json, text/event-stream").body(INITIALIZE)
                .when().post("/mcp")
                .then().statusCode(401);
    }

    @Test
    void crossSiteOriginIsRejectedEvenWithCredentials() {
        final TestUser user = TestUser.create();
        user.request().contentType(ContentType.JSON).accept("application/json, text/event-stream")
                .header("Origin", "https://evil.example")
                .body(INITIALIZE)
                .when().post("/mcp")
                .then().statusCode(403);
        user.request().contentType(ContentType.JSON).accept("application/json, text/event-stream")
                .header("Sec-Fetch-Site", "cross-site")
                .body(INITIALIZE)
                .when().post("/mcp")
                .then().statusCode(403);
    }

    @Test
    void requestsWithoutOriginOrFromTheAppItselfPass() {
        final TestUser user = TestUser.create();
        user.request().contentType(ContentType.JSON).accept("application/json, text/event-stream")
                .body(INITIALIZE)
                .when().post("/mcp")
                .then().statusCode(200);
        user.request().contentType(ContentType.JSON).accept("application/json, text/event-stream")
                .header("Sec-Fetch-Site", "same-origin")
                .body(INITIALIZE)
                .when().post("/mcp")
                .then().statusCode(200);
    }

    @Test
    void toolsAreListed() {
        final AtomicReference<List<String>> names = new AtomicReference<>();
        final McpAssured.McpStreamableTestClient client = TestUser.create().mcp();
        client.when()
                .toolsList(page -> names.set(page.tools().stream().map(tool -> tool.name()).toList()))
                .thenAssertResults();
        assertTrue(names.get().containsAll(List.of("listAccounts", "listCategories")), names::toString);
    }

    @Test
    void toolsThatOverwriteDataAreMarkedDestructive() {
        final AtomicReference<List<McpAssured.ToolInfo>> tools = new AtomicReference<>();
        TestUser.create().mcp().when().toolsList(page -> tools.set(page.tools())).thenAssertResults();
        final List<String> destructive = tools.get().stream()
                .filter(tool -> tool.annotations()
                        .filter(annotations -> !annotations.readOnlyHint())
                        .map(McpAssured.ToolAnnotations::destructiveHint)
                        .orElse(false))
                .map(McpAssured.ToolInfo::name)
                .sorted()
                .toList();
        assertEquals(List.of("categorizeTransactions", "createPatternRule", "createRule", "removeRefundLink",
                "updateRefundLink"),
                destructive);
    }

    @Test
    void reviewPromptIsListed() {
        final AtomicReference<List<String>> names = new AtomicReference<>();
        final McpAssured.McpStreamableTestClient client = TestUser.create().mcp();
        client.when()
                .promptsList(page -> names.set(page.prompts().stream().map(prompt -> prompt.name()).toList()))
                .thenAssertResults();
        assertTrue(names.get().contains("reviewMonth"), names::toString);
    }
}
