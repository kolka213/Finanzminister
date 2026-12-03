package de.finanzminister.dashboard;

import java.math.BigDecimal;

/**
 * Einnahmen und Ausgaben eines Monats ohne Umbuchungen und Wertpapiergeschäfte.
 *
 * @param month    Monat im Format {@code 2026-11}
 * @param expenses als positiver Betrag
 */
public record MonthlyCashflow(String month, BigDecimal income, BigDecimal expenses, BigDecimal net) {
}
