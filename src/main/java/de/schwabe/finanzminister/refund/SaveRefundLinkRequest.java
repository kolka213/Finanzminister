package de.schwabe.finanzminister.refund;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * @param bookingIds all bookings of the link: at least one expense and one refund
 */
public record SaveRefundLinkRequest(@NotNull @Size(min = 2, max = 200) List<@NotNull Long> bookingIds) {
}
