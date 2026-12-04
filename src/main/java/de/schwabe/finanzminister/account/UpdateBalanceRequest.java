package de.schwabe.finanzminister.account;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * @param balance     balance according to the bank
 * @param balanceDate reference date of the balance, defaults to today
 */
public record UpdateBalanceRequest(@NotNull BigDecimal balance, LocalDate balanceDate) {
}
