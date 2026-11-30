package de.finanzminister.booking;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Filter für die Umsatzliste. Alle Kriterien sind optional.
 */
public record BookingFilter(Optional<Long> accountId, Optional<Long> categoryId, Optional<Long> contractId,
        boolean uncategorized,
        Optional<LocalDate> from, Optional<LocalDate> to, Optional<String> search) {
}
