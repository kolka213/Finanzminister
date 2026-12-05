package de.schwabe.finanzminister.portfolio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/**
 * A booked buy or sell of a security.
 *
 * @param quantity  positive for a buy, negative for a sell
 * @param amount    cash movement of the booking including fees and taxes (negative for a buy)
 * @param unitPrice execution price, {@code null} if unknown
 */
record SecurityTrade(String isin, String name, LocalDate date, BigDecimal quantity, BigDecimal amount,
        BigDecimal unitPrice) {

    Optional<BigDecimal> unitPriceOptional() {
        return Optional.ofNullable(this.unitPrice);
    }
}
