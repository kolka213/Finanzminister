package de.schwabe.finanzminister.booking;

import de.schwabe.finanzminister.category.Category;
import de.schwabe.finanzminister.refund.RefundLink;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

public record BookingDto(Long id, Long accountId, String accountName, LocalDate bookingDate,
        @Nullable LocalDate valueDate, BigDecimal amount, String currency, @Nullable String bookingText,
        @Nullable String purpose, @Nullable String counterpartyName, @Nullable String counterpartyIban,
        @Nullable String creditorId, @Nullable String mccCode, BookingStatus status, @Nullable Long categoryId,
        @Nullable String categoryName, @Nullable String categoryCode, @Nullable String categoryColor,
        boolean categoryManual, @Nullable Long refundLinkId, BigDecimal nettedAmount, BigDecimal countedAmount) {

    public static BookingDto from(final Booking booking) {
        final Optional<Category> category = booking.getCategory();
        return new BookingDto(booking.getId(), booking.getAccount().getId(), booking.getAccount().getName(),
                booking.getBookingDate(), booking.getValueDate().orElse(null), booking.getAmount(),
                booking.getCurrency(), booking.getBookingText().orElse(null), booking.getPurpose().orElse(null),
                booking.getCounterpartyName().orElse(null), booking.getCounterpartyIban().orElse(null),
                booking.getCreditorId().orElse(null), booking.getMccCode().orElse(null), booking.getStatus(),
                category.map(Category::getId).orElse(null), category.map(Category::getName).orElse(null),
                category.flatMap(Category::getCode).orElse(null), category.map(Category::getColor).orElse(null),
                booking.isCategoryManual(), booking.getRefundLink().map(RefundLink::getId).orElse(null),
                booking.getNettedAmount(), booking.getCountedAmount());
    }
}
