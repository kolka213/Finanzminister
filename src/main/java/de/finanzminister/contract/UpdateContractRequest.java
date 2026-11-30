package de.finanzminister.contract;

import jakarta.validation.constraints.Size;

/**
 * Felder mit {@code null} bleiben unverändert.
 */
public record UpdateContractRequest(@Size(min = 1, max = 120) String name, Boolean ignored) {
}
