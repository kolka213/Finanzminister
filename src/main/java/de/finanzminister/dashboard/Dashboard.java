package de.finanzminister.dashboard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * @param savingsRate Anteil der Einnahmen, der übrig bleibt, in Prozent; {@code null} ohne Einnahmen
 * @param balances    leer, solange bei keinem Konto ein Kontostand hinterlegt ist
 */
public record Dashboard(LocalDate from, LocalDate to, BigDecimal income, BigDecimal expenses, Integer savingsRate,
        BigDecimal monthlyFixedCosts, long uncategorizedCount, List<MonthlyCashflow> months,
        List<CategorySpending> categories, List<BalancePoint> balances) {
}
