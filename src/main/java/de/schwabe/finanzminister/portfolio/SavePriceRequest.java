package de.schwabe.finanzminister.portfolio;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.jetbrains.annotations.Nullable;

/**
 * @param date price date; defaults to today
 */
public record SavePriceRequest(@NotNull @Positive BigDecimal price, @Nullable LocalDate date) {
}
