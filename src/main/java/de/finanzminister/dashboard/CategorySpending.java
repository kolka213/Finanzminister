package de.finanzminister.dashboard;

import java.math.BigDecimal;

/**
 * @param categoryId {@code null} für Umsätze ohne Kategorie
 * @param amount     Nettoausgaben als positiver Betrag
 */
public record CategorySpending(Long categoryId, String name, String color, BigDecimal amount) {
}
