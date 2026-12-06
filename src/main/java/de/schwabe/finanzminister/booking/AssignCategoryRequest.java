package de.schwabe.finanzminister.booking;

import org.jetbrains.annotations.Nullable;

/**
 * @param categoryId new category, {@code null} removes the category
 * @param createRule whether the assignment should create a rule for similar bookings
 */
public record AssignCategoryRequest(@Nullable Long categoryId, boolean createRule) {
}
