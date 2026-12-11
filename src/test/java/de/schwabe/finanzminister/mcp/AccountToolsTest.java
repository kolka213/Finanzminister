package de.schwabe.finanzminister.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.schwabe.finanzminister.testsupport.McpCalls;
import de.schwabe.finanzminister.testsupport.TestUser;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.path.json.JsonPath;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

@QuarkusTest
class AccountToolsTest {

    @Test
    void listsOnlyOwnAccounts() {
        final TestUser owner = TestUser.create();
        owner.createAccount("Giro", "DE11100000000000000001");
        TestUser.create().createAccount("Depot", "DE22100000000000000002");

        final JsonPath accounts = McpCalls.call(owner, "listAccounts", Map.of());
        assertEquals(List.of("Giro"), accounts.getList("accounts.name"));
    }

    @Test
    void listCategoriesContainsTheirKinds() {
        final JsonPath categories = McpCalls.call(TestUser.create(), "listCategories", Map.of());
        assertEquals("TRANSFER", categories.getString("categories.find { it.code == 'TRANSFERS' }.kind"));
    }
}
