package de.schwabe.finanzminister.common;

/**
 * Build information about the running application.
 *
 * @param version release version from the Maven project version, which Release Please bumps on every release
 */
public record AppInfo(String version) {
}
