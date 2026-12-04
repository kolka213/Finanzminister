package de.schwabe.finanzminister.booking;

import java.math.BigDecimal;
import java.util.List;

public record BookingPage(List<BookingDto> items, long totalCount, int page, int size, BigDecimal income,
        BigDecimal expenses) {
}
