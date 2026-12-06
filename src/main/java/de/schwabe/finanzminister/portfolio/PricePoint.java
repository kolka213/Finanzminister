package de.schwabe.finanzminister.portfolio;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A known price of a security on a day.
 */
record PricePoint(LocalDate date, BigDecimal price, PriceSource source) {
}
