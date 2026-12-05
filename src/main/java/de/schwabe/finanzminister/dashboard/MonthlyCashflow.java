package de.schwabe.finanzminister.dashboard;

import java.math.BigDecimal;

/**
 * Income and expenses of a month, excluding transfers and securities transactions.
 *
 * @param month    month in the format {@code 2026-11}
 * @param expenses as a positive amount
 */
public record MonthlyCashflow(String month, BigDecimal income, BigDecimal expenses, BigDecimal net) {
}
