package de.schwabe.finanzminister.forecast;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * An expected payment within the forecast period.
 *
 * @param amount signed amount: negative for debits, positive for income
 */
public record ForecastEntry(LocalDate date, String name, ForecastEntryKind kind, BigDecimal amount) {
}
