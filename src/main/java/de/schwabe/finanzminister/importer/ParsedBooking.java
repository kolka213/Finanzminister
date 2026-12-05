package de.schwabe.finanzminister.importer;

import de.schwabe.finanzminister.booking.BookingStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/**
 * A booking as read from an export file, before it is stored.
 * Optional values are {@code null}; use the accessor methods returning {@code Optional} for them.
 */
public record ParsedBooking(
        LocalDate bookingDate,
        LocalDate valueDate,
        BigDecimal amount,
        String currency,
        String bookingText,
        String purpose,
        String counterpartyName,
        String counterpartyIban,
        String counterpartyBic,
        String creditorId,
        String mandateReference,
        String endToEndReference,
        String mccCode,
        BookingStatus status,
        String externalId,
        SecurityTrade securityTrade) {

    /**
     * Securities part of a broker booking.
     *
     * @param quantity  positive for a buy, negative for a sell
     * @param unitPrice execution price per unit, {@code null} if unknown
     */
    public record SecurityTrade(String isin, String name, BigDecimal quantity, BigDecimal unitPrice) {

        public Optional<BigDecimal> unitPriceOptional() {
            return Optional.ofNullable(this.unitPrice);
        }
    }

    public Optional<String> externalIdOptional() {
        return Optional.ofNullable(this.externalId);
    }

    public Optional<SecurityTrade> securityTradeOptional() {
        return Optional.ofNullable(this.securityTrade);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private LocalDate bookingDate;
        private LocalDate valueDate;
        private BigDecimal amount;
        private String currency = "EUR";
        private String bookingText;
        private String purpose;
        private String counterpartyName;
        private String counterpartyIban;
        private String counterpartyBic;
        private String creditorId;
        private String mandateReference;
        private String endToEndReference;
        private String mccCode;
        private BookingStatus status = BookingStatus.BOOKED;
        private String externalId;
        private SecurityTrade securityTrade;

        private Builder() {
        }

        public Builder bookingDate(final LocalDate bookingDate) {
            this.bookingDate = bookingDate;
            return this;
        }

        public Builder valueDate(final LocalDate valueDate) {
            this.valueDate = valueDate;
            return this;
        }

        public Builder amount(final BigDecimal amount) {
            this.amount = amount;
            return this;
        }

        public Builder currency(final String currency) {
            this.currency = currency;
            return this;
        }

        public Builder bookingText(final String bookingText) {
            this.bookingText = bookingText;
            return this;
        }

        public Builder purpose(final String purpose) {
            this.purpose = purpose;
            return this;
        }

        public Builder counterpartyName(final String counterpartyName) {
            this.counterpartyName = counterpartyName;
            return this;
        }

        public Builder counterpartyIban(final String counterpartyIban) {
            this.counterpartyIban = counterpartyIban;
            return this;
        }

        public Builder counterpartyBic(final String counterpartyBic) {
            this.counterpartyBic = counterpartyBic;
            return this;
        }

        public Builder creditorId(final String creditorId) {
            this.creditorId = creditorId;
            return this;
        }

        public Builder mandateReference(final String mandateReference) {
            this.mandateReference = mandateReference;
            return this;
        }

        public Builder endToEndReference(final String endToEndReference) {
            this.endToEndReference = endToEndReference;
            return this;
        }

        public Builder mccCode(final String mccCode) {
            this.mccCode = mccCode;
            return this;
        }

        public Builder status(final BookingStatus status) {
            this.status = status;
            return this;
        }

        public Builder externalId(final String externalId) {
            this.externalId = externalId;
            return this;
        }

        public Builder securityTrade(final SecurityTrade securityTrade) {
            this.securityTrade = securityTrade;
            return this;
        }

        public ParsedBooking build() {
            return new ParsedBooking(this.bookingDate, this.valueDate, this.amount, this.currency, this.bookingText,
                    this.purpose, this.counterpartyName, this.counterpartyIban, this.counterpartyBic,
                    this.creditorId, this.mandateReference, this.endToEndReference, this.mccCode, this.status,
                    this.externalId, this.securityTrade);
        }
    }
}
