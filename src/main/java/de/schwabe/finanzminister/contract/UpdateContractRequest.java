package de.schwabe.finanzminister.contract;

import jakarta.validation.constraints.Size;

/**
 * Fields that are {@code null} stay unchanged.
 */
public record UpdateContractRequest(@Size(min = 1, max = 120) String name, Boolean ignored) {
}
