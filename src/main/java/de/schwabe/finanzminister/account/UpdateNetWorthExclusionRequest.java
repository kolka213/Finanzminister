package de.schwabe.finanzminister.account;

import jakarta.validation.constraints.NotNull;

/**
 * @param excluded whether the account is left out of net worth, the balance history and the forecast
 */
public record UpdateNetWorthExclusionRequest(@NotNull Boolean excluded) {
}
