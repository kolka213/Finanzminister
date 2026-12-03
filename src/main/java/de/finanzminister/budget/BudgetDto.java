package de.finanzminister.budget;

import java.math.BigDecimal;

/**
 * @param spent   Nettoausgaben im Monat (Erstattungen werden abgezogen)
 * @param percent Ausschöpfung in Prozent, kann über 100 liegen
 */
public record BudgetDto(Long id, Long categoryId, String categoryName, String categoryCode, String categoryColor,
        BigDecimal monthlyLimit, BigDecimal spent, BigDecimal remaining, int percent) {
}
