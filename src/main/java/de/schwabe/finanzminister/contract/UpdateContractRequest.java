package de.schwabe.finanzminister.contract;

import jakarta.validation.constraints.Size;
import org.jetbrains.annotations.Nullable;

/**
 * Fields that are {@code null} stay unchanged.
 */
public record UpdateContractRequest(@Size(min = 1, max = 120) @Nullable String name, @Nullable Boolean ignored) {
}
