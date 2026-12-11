package de.schwabe.finanzminister.refund;

import de.schwabe.finanzminister.booking.Booking;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/**
 * The data of a booking that refund netting and matching need.
 */
public record RefundItem(long id, LocalDate date, BigDecimal amount, Optional<String> counterparty) {

    public static RefundItem from(final Booking booking) {
        return new RefundItem(booking.getId(), booking.getBookingDate(), booking.getAmount(),
                booking.getCounterpartyName());
    }

    public boolean isDebit() {
        return this.amount.signum() < 0;
    }

    public boolean isCredit() {
        return this.amount.signum() > 0;
    }
}
