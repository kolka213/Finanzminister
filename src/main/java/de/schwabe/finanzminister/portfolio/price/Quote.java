package de.schwabe.finanzminister.portfolio.price;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Closing price of a security on a trading day, in euros.
 */
public record Quote(LocalDate date, BigDecimal price) {
}
