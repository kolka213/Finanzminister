package de.schwabe.finanzminister.testsupport;

import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Minimal JSON Schema check for MCP output schemas: types (including "null"), properties, items, required and
 * local {@code $ref}s. Enough to catch a schema that promises a value where the tool sends {@code null}.
 */
public final class JsonSchemaCheck {

    private final JsonObject root;
    private final List<String> problems = new ArrayList<>();

    private JsonSchemaCheck(final JsonObject root) {
        this.root = root;
    }

    /**
     * @return the mismatches between value and schema, empty if it conforms
     */
    public static List<String> problems(final JsonObject schema, final Object value) {
        final JsonSchemaCheck check = new JsonSchemaCheck(schema);
        check.check(schema, value, "$");
        return check.problems;
    }

    private void check(final JsonObject schema, final Object value, final String path) {
        final JsonObject resolved = this.resolve(schema);
        Optional.ofNullable(resolved.getValue("anyOf")).map(JsonArray.class::cast).ifPresentOrElse(
                options -> this.checkAnyOf(options, value, path), () -> this.checkSingle(resolved, value, path));
    }

    private void checkAnyOf(final JsonArray options, final Object value, final String path) {
        final boolean anyMatches = options.stream()
                .map(JsonObject.class::cast)
                .anyMatch(option -> JsonSchemaCheck.problems(this.withDefs(option), value).isEmpty());
        if (!anyMatches) {
            this.problems.add(path + ": matches no anyOf option");
        }
    }

    private JsonObject withDefs(final JsonObject option) {
        final JsonObject copy = option.copy();
        Optional.ofNullable(this.root.getJsonObject("$defs")).ifPresent(defs -> copy.put("$defs", defs));
        return copy;
    }

    private void checkSingle(final JsonObject schema, final Object value, final String path) {
        final List<String> types = this.types(schema);
        final String actual = JsonSchemaCheck.typeOf(value);
        final boolean typeOk = types.isEmpty() || types.contains(actual)
                || ("integer".equals(actual) && types.contains("number"));
        if (!typeOk) {
            this.problems.add(path + ": is " + actual + " but schema allows " + types);
            return;
        }
        if (value instanceof JsonObject object) {
            Optional.ofNullable(schema.getJsonArray("required")).ifPresent(required -> required.stream()
                    .map(String.class::cast)
                    .filter(name -> !object.containsKey(name))
                    .forEach(name -> this.problems.add(path + "." + name + ": required but missing")));
            Optional.ofNullable(schema.getJsonObject("properties")).ifPresent(properties -> properties.forEach(
                    (final Map.Entry<String, Object> property) -> Optional.of(property.getKey())
                            .filter(object::containsKey)
                            .ifPresent(name -> this.check((JsonObject) property.getValue(), object.getValue(name),
                                    path + "." + name))));
        }
        if (value instanceof JsonArray array) {
            Optional.ofNullable(schema.getJsonObject("items")).ifPresent(items -> {
                for (int i = 0; i < array.size(); i++) {
                    this.check(items, array.getValue(i), path + "[" + i + "]");
                }
            });
        }
    }

    private JsonObject resolve(final JsonObject schema) {
        return Optional.ofNullable(schema.getString("$ref"))
                .filter(ref -> ref.startsWith("#/"))
                .map(ref -> {
                    JsonObject current = this.root;
                    for (final String part : ref.substring(2).split("/")) {
                        current = current.getJsonObject(part);
                    }
                    return this.resolve(current);
                })
                .orElse(schema);
    }

    private List<String> types(final JsonObject schema) {
        final Object type = schema.getValue("type");
        if (type instanceof JsonArray array) {
            return array.stream().map(String.class::cast).toList();
        }
        return Optional.ofNullable(type).map(String.class::cast).map(List::of).orElse(List.of());
    }

    private static String typeOf(final Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof JsonObject) {
            return "object";
        }
        if (value instanceof JsonArray) {
            return "array";
        }
        if (value instanceof String) {
            return "string";
        }
        if (value instanceof Boolean) {
            return "boolean";
        }
        if (value instanceof Integer || value instanceof Long) {
            return "integer";
        }
        return "number";
    }
}
