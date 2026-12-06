package de.schwabe.finanzminister.common;

import io.quarkus.smallrye.openapi.OpenApiFilter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;
import org.eclipse.microprofile.openapi.OASFilter;
import org.eclipse.microprofile.openapi.models.Components;
import org.eclipse.microprofile.openapi.models.OpenAPI;
import org.eclipse.microprofile.openapi.models.PathItem;
import org.eclipse.microprofile.openapi.models.Paths;
import org.eclipse.microprofile.openapi.models.media.Schema;

/**
 * Marks every property of the schemas returned by the API as required.
 * <p>
 * Jackson writes all record components of a response, including {@code null} values, so a response property
 * is always present. Whether it can be {@code null} is documented with {@code @Schema(nullable = true)} on the
 * record component. Without this filter the TypeScript client generated from the spec would declare every
 * response property as optional.
 * <p>
 * Request schemas are left alone: their required properties come from the Bean Validation annotations.
 */
@OpenApiFilter(stages = OpenApiFilter.RunStage.BUILD)
public class ResponsePropertiesRequiredFilter implements OASFilter {

    private static final String SCHEMA_REF_PREFIX = "#/components/schemas/";

    @Override
    public void filterOpenAPI(final OpenAPI openAPI) {
        final Map<String, Schema> schemas = Optional.ofNullable(openAPI.getComponents())
                .map(Components::getSchemas)
                .orElse(Map.of());
        final Set<String> responseSchemas = new HashSet<>();
        Optional.ofNullable(openAPI.getPaths())
                .map(Paths::getPathItems)
                .orElse(Map.of())
                .values().stream()
                .map(PathItem::getOperations)
                .flatMap(operations -> operations.values().stream())
                .flatMap(operation -> Optional.ofNullable(operation.getResponses()).stream())
                .flatMap(responses -> Optional.ofNullable(responses.getAPIResponses()).stream())
                .flatMap(responses -> responses.values().stream())
                .flatMap(response -> Optional.ofNullable(response.getContent()).stream())
                .flatMap(content -> Optional.ofNullable(content.getMediaTypes()).stream())
                .flatMap(mediaTypes -> mediaTypes.values().stream())
                .flatMap(mediaType -> Optional.ofNullable(mediaType.getSchema()).stream())
                .forEach(schema -> this.collectReferences(schema, schemas, responseSchemas));
        responseSchemas.stream()
                .flatMap(name -> Optional.ofNullable(schemas.get(name)).stream())
                .forEach(schema -> Optional.ofNullable(schema.getProperties())
                        .filter(properties -> !properties.isEmpty())
                        .ifPresent(properties -> schema.setRequired(new ArrayList<>(properties.keySet()))));
    }

    /**
     * Adds the names of all component schemas the given schema references, directly or through nested schemas.
     */
    private void collectReferences(final Schema schema, final Map<String, Schema> schemas, final Set<String> found) {
        Optional.ofNullable(schema.getRef())
                .filter(ref -> ref.startsWith(SCHEMA_REF_PREFIX))
                .map(ref -> ref.substring(SCHEMA_REF_PREFIX.length()))
                .filter(found::add)
                .flatMap(name -> Optional.ofNullable(schemas.get(name)))
                .ifPresent(referenced -> this.collectReferences(referenced, schemas, found));
        this.nestedSchemas(schema).forEach(nested -> this.collectReferences(nested, schemas, found));
    }

    private Stream<Schema> nestedSchemas(final Schema schema) {
        return Stream.of(
                        Optional.ofNullable(schema.getProperties()).map(Map::values).stream()
                                .flatMap(Collection::stream),
                        Optional.ofNullable(schema.getItems()).stream(),
                        Optional.ofNullable(schema.getAdditionalPropertiesSchema()).stream(),
                        Optional.ofNullable(schema.getAnyOf()).stream().flatMap(List::stream),
                        Optional.ofNullable(schema.getOneOf()).stream().flatMap(List::stream),
                        Optional.ofNullable(schema.getAllOf()).stream().flatMap(List::stream))
                .flatMap(Function.identity());
    }
}
