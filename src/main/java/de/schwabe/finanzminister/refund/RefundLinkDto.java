package de.schwabe.finanzminister.refund;

import de.schwabe.finanzminister.booking.BookingDto;
import java.math.BigDecimal;
import java.util.List;

/**
 * A refund link with its bookings, oldest first.
 *
 * @param expenses  sum of the linked expenses, positive
 * @param refunds   sum of the linked refunds, positive
 * @param netted    amount that nets out of income and of expenses
 * @param remainder refunds minus expenses: negative if part of the expenses is not refunded, positive if more
 *                  was refunded than spent
 */
public record RefundLinkDto(Long id, List<BookingDto> bookings, BigDecimal expenses, BigDecimal refunds,
        BigDecimal netted, BigDecimal remainder) {
}
