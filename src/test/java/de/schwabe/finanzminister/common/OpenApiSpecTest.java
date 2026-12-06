package de.schwabe.finanzminister.common;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Keeps the committed OpenAPI spec in sync with the backend.
 * <p>
 * The Angular client in {@code src/main/webui/src/app/api} is generated from {@code src/main/webui/openapi.json}
 * (see {@code ng-openapi-gen.json}), so the frontend build needs no running backend. When the API changes, this
 * test writes the new spec to that file and fails once; commit the updated file together with the API change.
 */
@QuarkusTest
class OpenApiSpecTest {

    private static final Path SPEC_FILE = Path.of("src/main/webui/openapi.json");

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @TestSecurity(user = "admin", roles = "admin")
    void committedSpecMatchesBackend() {
        final String actual = this.fetchSpec();
        final Optional<String> committed = this.readCommittedSpec();
        final boolean upToDate = committed
                .map(this::parse)
                .filter(this.parse(actual)::equals)
                .isPresent();
        if (!upToDate) {
            this.write(actual);
            fail(SPEC_FILE + " was out of date and has been regenerated. Review and commit it, "
                    + "then run the frontend build so the Angular client is regenerated too.");
        }
    }

    @Test
    @TestSecurity(user = "admin", roles = "admin")
    void operationIdsAreUnique() {
        final JsonNode paths = this.parse(this.fetchSpec()).path("paths");
        final List<String> operationIds = paths.valueStream()
                .flatMap(JsonNode::valueStream)
                .map(operation -> operation.path("operationId").asString(""))
                .toList();
        final List<String> duplicates = operationIds.stream()
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                .entrySet().stream()
                .filter(entry -> entry.getValue() > 1)
                .map(Map.Entry::getKey)
                .sorted()
                .toList();
        assertEquals(List.of(), duplicates, "Operation ids become method names of the generated Angular services");
        assertEquals(List.of(), operationIds.stream().filter(String::isEmpty).toList(),
                "Every operation needs an operation id");
    }

    private String fetchSpec() {
        return given()
                .queryParam("format", "json")
                .when().get("/q/openapi")
                .then()
                .statusCode(200)
                .extract().asString();
    }

    private Optional<String> readCommittedSpec() {
        return Optional.of(SPEC_FILE)
                .filter(Files::exists)
                .map(file -> {
                    try {
                        return Files.readString(file);
                    } catch (final IOException e) {
                        throw new UncheckedIOException(e);
                    }
                });
    }

    private void write(final String spec) {
        try {
            Files.writeString(SPEC_FILE, spec.endsWith("\n") ? spec : spec + "\n");
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private JsonNode parse(final String json) {
        return this.objectMapper.readTree(json);
    }
}
