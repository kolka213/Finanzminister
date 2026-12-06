package de.schwabe.finanzminister.dashboard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * @param savingsRate share of income that is left over, in percent; {@code null} without income
 * @param balances    empty as long as no account has a balance set
 */
public record Dashboard(LocalDate from, LocalDate to, BigDecimal income, BigDecimal expenses,
        @Nullable Integer savingsRate, BigDecimal monthlyFixedCosts, long uncategorizedCount,
        List<MonthlyCashflow> months, List<CategorySpending> categories, List<BalancePoint> balances) {
}
