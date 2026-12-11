package de.schwabe.finanzminister.refund;

import de.schwabe.finanzminister.booking.BookingDto;
import java.util.List;

/**
 * Bookings that can be linked with a booking, suggested ones first, then by distance in time.
 *
 * @param suggestedBookingIds bookings that together match the booking's amount exactly; empty if none do
 */
public record RefundCandidates(List<BookingDto> candidates, List<Long> suggestedBookingIds) {
}
