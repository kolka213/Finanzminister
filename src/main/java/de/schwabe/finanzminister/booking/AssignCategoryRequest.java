package de.schwabe.finanzminister.booking;

/**
 * @param categoryId new category, {@code null} removes the category
 * @param createRule whether the assignment should create a rule for similar bookings
 */
public record AssignCategoryRequest(Long categoryId, boolean createRule) {
}
