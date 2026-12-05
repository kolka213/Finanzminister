package de.schwabe.finanzminister.forecast;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Expected total balance at the end of a day.
 */
public record ForecastPoint(LocalDate date, BigDecimal balance) {
}
