package de.schwabe.finanzminister.common;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import java.net.URI;
import java.util.Optional;
import java.util.Set;
import org.jboss.resteasy.reactive.server.ServerRequestFilter;

/**
 * Protection against cross-site request forgery. Browsers send stored HTTP Basic credentials with every request,
 * also with a form that another website submits to this app. Such requests carry an {@code Origin} header of the
 * other site, so changing requests are only accepted without an origin (non-browser clients) or from this host.
 */
public class SameOriginFilter {

    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS");

    @ServerRequestFilter
    public Optional<Response> rejectCrossOrigin(final ContainerRequestContext request) {
        return Optional.of(request)
                .filter(candidate -> !SAFE_METHODS.contains(candidate.getMethod()))
                .filter(candidate -> this.isCrossOrigin(candidate))
                .map(candidate -> Response.status(Response.Status.FORBIDDEN).build());
    }

    /**
     * Modern browsers send {@code Sec-Fetch-Site}, which also works behind a reverse proxy that changes the
     * {@code Host} header. Only without it the {@code Origin} is compared with the {@code Host}.
     */
    private boolean isCrossOrigin(final ContainerRequestContext request) {
        return Optional.ofNullable(request.getHeaderString("Sec-Fetch-Site"))
                .map(site -> !site.equals("same-origin") && !site.equals("none"))
                .orElseGet(() -> Optional.ofNullable(request.getHeaderString("Origin"))
                        .map(origin -> !this.authorityOf(origin).equals(
                                Optional.ofNullable(request.getHeaderString(HttpHeaders.HOST))))
                        .orElse(false));
    }

    private Optional<String> authorityOf(final String origin) {
        try {
            return Optional.ofNullable(URI.create(origin).getRawAuthority());
        } catch (final IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
