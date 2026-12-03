package de.finanzminister.dashboard;

import java.math.BigDecimal;

/**
 * @param categoryId {@code null} für Umsätze ohne Kategorie
 * @param code       code of a default category, {@code null} otherwise
 * @param amount     Nettoausgaben als positiver Betrag
 */
public record CategorySpending(Long categoryId, String name, String code, String color, BigDecimal amount) {
}
