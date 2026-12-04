package de.schwabe.finanzminister.budget;

import java.math.BigDecimal;
import java.util.List;

public record BudgetOverview(String month, List<BudgetDto> budgets, BigDecimal totalLimit, BigDecimal totalSpent) {
}
