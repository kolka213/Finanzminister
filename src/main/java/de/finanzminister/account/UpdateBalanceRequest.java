package de.finanzminister.account;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * @param balance     Kontostand laut Bank
 * @param balanceDate Stichtag des Kontostands, Standard ist heute
 */
public record UpdateBalanceRequest(@NotNull BigDecimal balance, LocalDate balanceDate) {
}
