package de.schwabe.finanzminister.dashboard;

import java.math.BigDecimal;
import org.jetbrains.annotations.Nullable;

/**
 * @param categoryId {@code null} for bookings without a category
 * @param code       code of a default category, {@code null} otherwise
 * @param amount     net spending as a positive amount
 */
public record CategorySpending(@Nullable Long categoryId, String name, @Nullable String code, String color,
        BigDecimal amount) {
}
