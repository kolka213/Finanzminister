package de.schwabe.finanzminister.dashboard;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Sum of the month-end balances of all accounts that have a balance set.
 */
public record BalancePoint(LocalDate date, BigDecimal balance) {
}
