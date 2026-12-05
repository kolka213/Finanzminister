package de.schwabe.finanzminister.portfolio;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Net worth at a month end.
 *
 * @param cash       sum of the balances of all accounts that have a balance set
 * @param securities value of the portfolio holdings
 */
public record NetWorthPoint(LocalDate date, BigDecimal cash, BigDecimal securities, BigDecimal total) {
}
