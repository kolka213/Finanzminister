package de.schwabe.finanzminister.importer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.schwabe.finanzminister.booking.BookingStatus;
import de.schwabe.finanzminister.common.ErrorCode;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class SparkasseCsvParserTest {

    private final SparkasseCsvParser parser = new SparkasseCsvParser();

    @Test
    void parsesAllRows() {
        final List<ParsedBooking> bookings = this.parse("sparkasse-camt-v2.csv");
        assertEquals(8, bookings.size());
    }

    @Test
    void readsPendingDirectDebit() {
        final ParsedBooking prime = this.parse("sparkasse-camt-v2.csv").get(0);
        assertEquals(LocalDate.of(2026, 11, 30), prime.bookingDate());
        assertEquals(LocalDate.of(2026, 12, 1), prime.valueDate());
        assertEquals(new BigDecimal("-2.99"), prime.amount());
        assertEquals(BookingStatus.PENDING, prime.status());
        assertEquals("DE96ZZZ00000999999", prime.creditorId());
        assertEquals("MANDAT-1", prime.mandateReference());
        assertEquals("AMAZON DIGITAL GERMANY GMBH", prime.counterpartyName());
        assertEquals("DE07300308800013011001", prime.counterpartyIban());
    }

    @Test
    void readsThousandsSeparatorAndUmlauts() {
        final ParsedBooking loan = this.parse("sparkasse-camt-v2.csv").get(1);
        assertEquals(new BigDecimal("-1234.56"), loan.amount());
        assertEquals(BookingStatus.BOOKED, loan.status());
        assertTrue(loan.purpose().contains("Für 01.11.2026"), loan.purpose());
    }

    @Test
    void dropsPlaceholderAccountNumbers() {
        final ParsedBooking fee = this.parse("sparkasse-camt-v2.csv").get(6);
        assertEquals("ENTGELTABSCHLUSS", fee.bookingText());
        assertNull(fee.counterpartyIban());
        assertNull(fee.counterpartyBic());
        assertNull(fee.counterpartyName());
    }

    @Test
    void rejectsOtherFormats() {
        final InputStream input = new ByteArrayInputStream("\"a\",\"b\"\n\"1\",\"2\"\n".getBytes(StandardCharsets.UTF_8));
        final ImportException exception = assertThrows(ImportException.class, () -> this.parser.parse(input));
        assertEquals(ErrorCode.IMPORT_NOT_SPARKASSE, exception.getCode());
        assertEquals("The file is not a Sparkasse export in CSV-CAMT V2 format", exception.getMessage());
    }

    private List<ParsedBooking> parse(final String file) {
        return this.parser.parse(this.getClass().getResourceAsStream("/import/" + file));
    }
}
