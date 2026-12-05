package de.schwabe.finanzminister.budget;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record SaveBudgetRequest(@NotNull Long categoryId, @NotNull @DecimalMin("0.01") BigDecimal monthlyLimit) {
}
