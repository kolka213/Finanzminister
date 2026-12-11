package de.schwabe.finanzminister.mcp;

import com.github.victools.jsonschema.generator.FieldScope;
import com.github.victools.jsonschema.generator.SchemaGeneratorConfigBuilder;
import io.quarkiverse.mcp.server.runtime.SchemaGeneratorConfigCustomizer;
import jakarta.inject.Singleton;
import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.jboss.jandex.ClassInfo;
import org.jboss.jandex.DotName;
import org.jboss.jandex.Index;
import org.jetbrains.annotations.Nullable;

/**
 * Lets the generated MCP output schemas allow {@code null} for DTO components marked {@link Nullable}, the same
 * marker the OpenAPI spec uses. Without it the schema promises e.g. an integer {@code categoryId} for every
 * transaction, and clients like Claude reject the results of uncategorized transactions.
 * <p>
 * {@link Nullable} is not visible through reflection (class retention), so the class file is read with Jandex.
 */
@Singleton
public class NullableOutputSchema implements SchemaGeneratorConfigCustomizer {

    private static final DotName NULLABLE = DotName.createSimple(Nullable.class);

    private final Map<Class<?>, Optional<ClassInfo>> classes = new ConcurrentHashMap<>();

    @Override
    public void customize(final SchemaGeneratorConfigBuilder builder) {
        builder.forFields().withNullableCheck(this::isNullable);
    }

    private boolean isNullable(final FieldScope field) {
        return this.classes.computeIfAbsent(field.getDeclaringType().getErasedType(), NullableOutputSchema::read)
                .map(info -> info.field(field.getDeclaredName()))
                .map(info -> info.hasDeclaredAnnotation(NULLABLE))
                .orElse(false);
    }

    private static Optional<ClassInfo> read(final Class<?> type) {
        try {
            return Optional.of(Index.singleClass(type));
        } catch (final IOException | RuntimeException e) {
            return Optional.empty();
        }
    }
}
