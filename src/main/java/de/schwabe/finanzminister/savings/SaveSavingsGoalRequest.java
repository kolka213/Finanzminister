package de.schwabe.finanzminister.savings;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

/**
 * @param targetDate  optional date by which the goal should be reached
 * @param accountId   optional account whose balance counts as saved; without it {@code savedAmount} is used
 * @param savedAmount manually tracked saved amount, defaults to 0
 */
public record SaveSavingsGoalRequest(@NotBlank @Size(max = 100) String name,
        @NotNull @DecimalMin("0.01") BigDecimal targetAmount, @Nullable LocalDate targetDate, @Nullable Long accountId,
        @DecimalMin("0") @Nullable BigDecimal savedAmount) {

    public Optional<LocalDate> optionalTargetDate() {
        return Optional.ofNullable(this.targetDate);
    }

    public Optional<Long> optionalAccountId() {
        return Optional.ofNullable(this.accountId);
    }

    public BigDecimal savedAmountOrZero() {
        return Optional.ofNullable(this.savedAmount).orElse(BigDecimal.ZERO);
    }
}
