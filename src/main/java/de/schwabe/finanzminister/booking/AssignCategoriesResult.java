package de.schwabe.finanzminister.booking;

import java.util.List;

/**
 * Result of setting one category on several bookings.
 *
 * @param changed  number of bookings
 * @param bookings the bookings after the change
 */
public record AssignCategoriesResult(int changed, List<BookingDto> bookings) {
}
