package de.finanzminister.dashboard;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Summe der Kontostände aller Konten mit hinterlegtem Stand zum Monatsende.
 */
public record BalancePoint(LocalDate date, BigDecimal balance) {
}
