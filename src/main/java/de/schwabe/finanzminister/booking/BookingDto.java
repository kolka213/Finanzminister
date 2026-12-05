package de.schwabe.finanzminister.booking;

import de.schwabe.finanzminister.category.Category;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

public record BookingDto(Long id, Long accountId, String accountName, LocalDate bookingDate, LocalDate valueDate,
        BigDecimal amount, String currency, String bookingText, String purpose, String counterpartyName,
        String counterpartyIban, String creditorId, String mccCode, BookingStatus status, Long categoryId,
        String categoryName, String categoryCode, String categoryColor, boolean categoryManual) {

    public static BookingDto from(final Booking booking) {
        final Optional<Category> category = booking.getCategory();
        return new BookingDto(booking.getId(), booking.getAccount().getId(), booking.getAccount().getName(),
                booking.getBookingDate(), booking.getValueDate().orElse(null), booking.getAmount(),
                booking.getCurrency(), booking.getBookingText().orElse(null), booking.getPurpose().orElse(null),
                booking.getCounterpartyName().orElse(null), booking.getCounterpartyIban().orElse(null),
                booking.getCreditorId().orElse(null), booking.getMccCode().orElse(null), booking.getStatus(),
                category.map(Category::getId).orElse(null), category.map(Category::getName).orElse(null),
                category.flatMap(Category::getCode).orElse(null), category.map(Category::getColor).orElse(null),
                booking.isCategoryManual());
    }
}
