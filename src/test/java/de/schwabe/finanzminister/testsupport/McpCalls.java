package de.schwabe.finanzminister.testsupport;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkiverse.mcp.server.test.McpAssured;
import io.restassured.path.json.JsonPath;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Calls MCP tools as a {@link TestUser} and returns their JSON result or error text.
 */
public final class McpCalls {

    private McpCalls() {
    }

    /**
     * Calls a tool that must succeed and parses its text content as JSON.
     */
    public static JsonPath call(final TestUser user, final String tool, final Map<String, Object> arguments) {
        return JsonPath.from(McpCalls.text(user, tool, arguments, false));
    }

    /**
     * Calls a tool that must fail and returns the error message.
     */
    public static String error(final TestUser user, final String tool, final Map<String, Object> arguments) {
        return McpCalls.text(user, tool, arguments, true);
    }

    private static String text(final TestUser user, final String tool, final Map<String, Object> arguments,
            final boolean expectError) {
        final AtomicReference<String> text = new AtomicReference<>();
        final McpAssured.McpStreamableTestClient client = user.mcp();
        client.when()
                .toolsCall(tool, arguments, response -> {
                    if (expectError) {
                        assertTrue(response.isError(), () -> tool + " should fail");
                    } else {
                        assertFalse(response.isError(), () -> tool + " failed: "
                                + response.firstContent().asText().text());
                    }
                    text.set(response.firstContent().asText().text());
                })
                .thenAssertResults();
        client.disconnect();
        return text.get();
    }
}
