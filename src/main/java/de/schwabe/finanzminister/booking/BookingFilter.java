package de.schwabe.finanzminister.booking;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Filter for the booking list. All criteria are optional.
 */
public record BookingFilter(Optional<Long> accountId, Optional<Long> categoryId, Optional<Long> contractId,
        boolean uncategorized,
        Optional<LocalDate> from, Optional<LocalDate> to, Optional<String> search) {
}
