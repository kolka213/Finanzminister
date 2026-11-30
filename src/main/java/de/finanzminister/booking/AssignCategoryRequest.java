package de.finanzminister.booking;

/**
 * @param categoryId neue Kategorie, {@code null} entfernt die Kategorie
 * @param createRule ob aus der Zuordnung eine Regel für ähnliche Umsätze entstehen soll
 */
public record AssignCategoryRequest(Long categoryId, boolean createRule) {
}
