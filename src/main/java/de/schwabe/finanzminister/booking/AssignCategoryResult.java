package de.schwabe.finanzminister.booking;

import de.schwabe.finanzminister.rule.RuleDto;
import org.jetbrains.annotations.Nullable;

/**
 * @param booking       the changed booking
 * @param rule          the created rule, if one was created
 * @param recategorized number of other bookings whose category changed because of the rule
 */
public record AssignCategoryResult(BookingDto booking, @Nullable RuleDto rule, int recategorized) {
}
