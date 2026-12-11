package de.schwabe.finanzminister.mcp;

import io.vertx.core.http.HttpServerRequest;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import java.net.URI;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Guards the MCP endpoint before the MCP server sees a request.
 * <p>
 * The app usually runs in Docker and listens on all interfaces, which switches off the extension's own DNS
 * rebinding check, and {@code common.SameOriginFilter} only covers JAX-RS. A browser would send the saved Basic
 * credentials along with a request that another website makes, so every request with a foreign {@code Origin} or
 * {@code Sec-Fetch-Site: cross-site} is rejected. MCP clients like Claude Code send neither header.
 * {@code finanzminister.mcp.enabled=false} switches the endpoint off.
 */
@ApplicationScoped
public class McpGuard {

    private static final int BEFORE_MCP_ROUTES = -1000;

    private final boolean enabled;

    public McpGuard(@ConfigProperty(name = "finanzminister.mcp.enabled", defaultValue = "true")
            final boolean enabled) {
        this.enabled = enabled;
    }

    void register(@Observes final Router router) {
        router.route("/mcp*").order(BEFORE_MCP_ROUTES).handler(this::guard);
    }

    private void guard(final RoutingContext context) {
        final Optional<Integer> rejection = Optional.of(context.request())
                .map(request -> !this.enabled ? 404 : this.isCrossSite(request) ? 403 : 0)
                .filter(status -> status != 0);
        rejection.ifPresentOrElse(status -> context.response().setStatusCode(status).end(), context::next);
    }

    /**
     * Same rule as {@code SameOriginFilter}: {@code Sec-Fetch-Site} when present, otherwise {@code Origin} against
     * {@code Host}.
     */
    boolean isCrossSite(final HttpServerRequest request) {
        return Optional.ofNullable(request.getHeader("Sec-Fetch-Site"))
                .map(site -> !site.equals("same-origin") && !site.equals("none"))
                .orElseGet(() -> Optional.ofNullable(request.getHeader("Origin"))
                        .map(origin -> !McpGuard.authorityOf(origin)
                                .equals(Optional.ofNullable(request.getHeader("Host"))))
                        .orElse(false));
    }

    private static Optional<String> authorityOf(final String origin) {
        try {
            return Optional.ofNullable(URI.create(origin).getRawAuthority());
        } catch (final IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
