package de.schwabe.finanzminister.budget;

import java.math.BigDecimal;

/**
 * @param spent   net spending in the month (refunds are deducted)
 * @param percent utilization in percent, may exceed 100
 */
public record BudgetDto(Long id, Long categoryId, String categoryName, String categoryCode, String categoryColor,
        BigDecimal monthlyLimit, BigDecimal spent, BigDecimal remaining, int percent) {
}
