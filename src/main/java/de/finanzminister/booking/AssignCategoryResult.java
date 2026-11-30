package de.finanzminister.booking;

import de.finanzminister.rule.RuleDto;

/**
 * @param booking       der geänderte Umsatz
 * @param rule          die angelegte Regel, falls eine entstanden ist
 * @param recategorized Anzahl weiterer Umsätze, deren Kategorie sich durch die Regel geändert hat
 */
public record AssignCategoryResult(BookingDto booking, RuleDto rule, int recategorized) {
}
