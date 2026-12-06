package de.schwabe.finanzminister.common;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Exposes the application version so the UI can show which release is running.
 * Quarkus fills {@code quarkus.application.version} at build time from the pom.xml version,
 * so the value is baked into the JAR and Docker image.
 */
@Path("/info")
public class AppInfoResource {

    private final String version;

    public AppInfoResource(@ConfigProperty(name = "quarkus.application.version") final String version) {
        this.version = version;
    }

    @GET
    public AppInfo info() {
        return new AppInfo(this.version);
    }
}
