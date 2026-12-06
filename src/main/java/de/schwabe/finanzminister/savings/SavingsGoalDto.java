package de.schwabe.finanzminister.savings;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.jetbrains.annotations.Nullable;

/**
 * @param savedAmount   manually tracked amount, only used without a linked account
 * @param currentAmount amount counted towards the goal: the account balance today, otherwise {@code savedAmount}
 * @param remaining     amount still missing, at least 0
 * @param percent       progress in percent, between 0 and 100
 * @param monthlyRate   amount to save per month (this month included) to reach the goal by the target date;
 *                      {@code null} without a target date or when the goal is reached
 * @param overdue       the target date has passed and the goal is not reached
 */
public record SavingsGoalDto(Long id, String name, BigDecimal targetAmount, @Nullable LocalDate targetDate,
        @Nullable Long accountId, @Nullable String accountName, BigDecimal savedAmount, BigDecimal currentAmount,
        BigDecimal remaining, int percent, @Nullable BigDecimal monthlyRate, boolean reached, boolean overdue) {
}
