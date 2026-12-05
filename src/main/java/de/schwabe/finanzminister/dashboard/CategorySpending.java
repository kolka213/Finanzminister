package de.schwabe.finanzminister.dashboard;

import java.math.BigDecimal;

/**
 * @param categoryId {@code null} for bookings without a category
 * @param code       code of a default category, {@code null} otherwise
 * @param amount     net spending as a positive amount
 */
public record CategorySpending(Long categoryId, String name, String code, String color, BigDecimal amount) {
}
