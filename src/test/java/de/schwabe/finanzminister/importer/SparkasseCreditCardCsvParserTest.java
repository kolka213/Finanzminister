package de.schwabe.finanzminister.importer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import de.schwabe.finanzminister.booking.BookingStatus;
import de.schwabe.finanzminister.common.ErrorCode;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class SparkasseCreditCardCsvParserTest {

    private final SparkasseCreditCardCsvParser parser = new SparkasseCreditCardCsvParser();

    @Test
    void readsCardPaymentWithMerchantCode() {
        final ParsedBooking internet = this.parse().get(0);
        assertEquals(LocalDate.of(2026, 12, 10), internet.bookingDate());
        assertEquals(LocalDate.of(2026, 12, 9), internet.valueDate());
        assertEquals(new BigDecimal("-29.00"), internet.amount());
        assertEquals("EUR", internet.currency());
        assertEquals(BookingStatus.BOOKED, internet.status());
        assertEquals("Kartenumsatz", internet.bookingText());
        assertEquals("MUSTER INTERNET Musterstadt DE", internet.counterpartyName());
        assertEquals("4812", internet.mccCode());
        assertEquals("20260000000000000001", internet.externalId());
        assertNull(internet.purpose());
    }

    @Test
    void keepsTheOriginalAmountOfForeignCurrencyPayments() {
        final ParsedBooking cloud = this.parse().get(1);
        assertEquals(new BigDecimal("-11.09"), cloud.amount());
        assertEquals("Abo Dezember · Originalbetrag 12,00 USD, Kurs 1,0823", cloud.purpose());
    }

    @Test
    void settlementAndCardFeeAreBankTexts() {
        final List<ParsedBooking> bookings = this.parse();
        final ParsedBooking settlement = bookings.get(2);
        assertEquals("Einzug des Rechnungsbetrages", settlement.bookingText());
        assertNull(settlement.counterpartyName());
        assertNull(settlement.mccCode());
        assertEquals(new BigDecimal("30.32"), settlement.amount());
        assertEquals("KARTENPREIS", bookings.get(4).bookingText());
        assertEquals(new BigDecimal("6.00"), bookings.get(3).amount());
        assertEquals(6, bookings.size());
    }

    @Test
    void rejectsOtherFormats() {
        final ImportException error = assertThrows(ImportException.class,
                () -> this.parser.parse(this.resource("vr-bank.csv")));
        assertEquals(ErrorCode.IMPORT_NOT_SPARKASSE_CREDIT_CARD, error.getCode());
    }

    private List<ParsedBooking> parse() {
        return this.parser.parse(this.resource("sparkasse-credit-card.csv"));
    }

    private InputStream resource(final String name) {
        return this.getClass().getResourceAsStream("/import/" + name);
    }
}
