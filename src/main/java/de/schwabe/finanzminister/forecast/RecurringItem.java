package de.schwabe.finanzminister.forecast;

import de.schwabe.finanzminister.contract.BillingInterval;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A payment that repeats at a fixed interval, such as a contract or a salary.
 *
 * @param amount  signed amount per occurrence: negative for debits, positive for income
 * @param nextDue expected date of the next occurrence; may lie in the past if it is overdue
 */
public record RecurringItem(String name, ForecastEntryKind kind, BigDecimal amount, BillingInterval interval,
        LocalDate nextDue) {
}
