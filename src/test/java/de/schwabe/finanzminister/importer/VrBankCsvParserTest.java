package de.schwabe.finanzminister.importer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import de.schwabe.finanzminister.booking.BookingStatus;
import de.schwabe.finanzminister.common.ErrorCode;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class VrBankCsvParserTest {

    private static final String HEADER = "Bezeichnung Auftragskonto;IBAN Auftragskonto;BIC Auftragskonto;"
            + "Bankname Auftragskonto;Buchungstag;Valutadatum;Name Zahlungsbeteiligter;IBAN Zahlungsbeteiligter;"
            + "BIC (SWIFT-Code) Zahlungsbeteiligter;Buchungstext;Verwendungszweck;Betrag;Waehrung;"
            + "Saldo nach Buchung;Bemerkung;Kategorie;Gekennzeichneter Umsatz;Glaeubiger ID;Mandatsreferenz";

    private final VrBankCsvParser parser = new VrBankCsvParser();

    @Test
    void parsesAllRows() {
        final List<ParsedBooking> bookings = this.parse("vr-bank.csv");
        assertEquals(7, bookings.size());
    }

    @Test
    void readsDirectDebitAndStripsSepaTagsFromPurpose() {
        final ParsedBooking insurance = this.parse("vr-bank.csv").get(0);
        assertEquals(LocalDate.of(2026, 12, 4), insurance.bookingDate());
        assertEquals(LocalDate.of(2026, 12, 4), insurance.valueDate());
        assertEquals(new BigDecimal("-12.34"), insurance.amount());
        assertEquals("EUR", insurance.currency());
        assertEquals(BookingStatus.BOOKED, insurance.status());
        assertEquals("Basislastschrift", insurance.bookingText());
        assertEquals("Beitrag Hausrat Vertrag 0000-TEST-01", insurance.purpose());
        assertEquals("Muster Versicherung AG", insurance.counterpartyName());
        assertEquals("DE86100000004711000002", insurance.counterpartyIban());
        assertEquals("MARKDEF1100", insurance.counterpartyBic());
        assertEquals("DE98ZZZ09999999999", insurance.creditorId());
        assertEquals("MANDAT-VR-1", insurance.mandateReference());
        assertEquals("VERS-2026-12-0001", insurance.endToEndReference());
    }

    @Test
    void collapsesWhitespaceInCardPayments() {
        final ParsedBooking card = this.parse("vr-bank.csv").get(1);
        assertEquals("Kartenzahlung girocard", card.bookingText());
        assertEquals("Supermarkt Beispiel/Musterstadt/DE 02.12.2026 um 17:45:12 Uhr 00000001/000001/ECTL/NPIN "
                + "12030000/4711000001/1/1229 REF 000001/000001", card.purpose());
        assertNull(card.endToEndReference());
    }

    @Test
    void readsUmlautsAndTanTag() {
        final ParsedBooking transfer = this.parse("vr-bank.csv").get(2);
        assertEquals("Überweisungsauftrag", transfer.bookingText());
        assertEquals("Geburtstag für Oma", transfer.purpose());
        assertEquals(new BigDecimal("-40.00"), transfer.amount());
    }

    @Test
    void readsCashWithdrawalWithoutCounterpartyAccount() {
        final ParsedBooking cash = this.parse("vr-bank.csv").get(3);
        assertEquals("Auszahlung girocard", cash.bookingText());
        assertNull(cash.counterpartyIban());
        assertNull(cash.counterpartyBic());
        assertNull(cash.creditorId());
    }

    @Test
    void readsThousandsSeparatorInCredits() {
        final ParsedBooking salary = this.parse("vr-bank.csv").get(4);
        assertEquals(new BigDecimal("2345.67"), salary.amount());
        assertEquals("Gehalt November 2026", salary.purpose());
        assertEquals("LOHN-2026-11", salary.endToEndReference());
    }

    @Test
    void ignoresNotProvidedEndToEndReference() {
        final ParsedBooking energy = this.parse("vr-bank.csv").get(5);
        assertEquals("Abschlag Strom Körperschaft öffentlichen Rechts", energy.purpose());
        assertNull(energy.endToEndReference());
    }

    @Test
    void readsClosingWithDifferentValueDate() {
        final ParsedBooking closing = this.parse("vr-bank.csv").get(6);
        assertEquals("Abschluss", closing.bookingText());
        assertEquals(LocalDate.of(2026, 11, 30), closing.bookingDate());
        assertEquals(LocalDate.of(2026, 12, 1), closing.valueDate());
        assertNull(closing.counterpartyName());
    }

    @Test
    void readsWindows1252Exports() {
        final String csv = HEADER + "\r\nGirokonto;DE38120300004711000001;GENODEF1XXX;Beispiel VR Bank eG;"
                + "05.12.2026;05.12.2026;Bäckerei Müller;;;Kartenzahlung girocard;Brötchen für Frühstück;"
                + "-3,50;EUR;100,00;;;;;\r\n";
        final ParsedBooking bakery = this.parse(csv, Charset.forName("windows-1252")).getFirst();
        assertEquals("Bäckerei Müller", bakery.counterpartyName());
        assertEquals("Brötchen für Frühstück", bakery.purpose());
        assertEquals(new BigDecimal("-3.50"), bakery.amount());
    }

    @Test
    void readsUtf8WithoutBom() {
        final String csv = HEADER + "\nGirokonto;DE38120300004711000001;GENODEF1XXX;Beispiel VR Bank eG;"
                + "05.12.2026;;Bäckerei Müller;;;Kartenzahlung girocard;Brötchen;-3,50;EUR;100,00;;;;;\n";
        final ParsedBooking bakery = this.parse(csv, StandardCharsets.UTF_8).getFirst();
        assertEquals("Bäckerei Müller", bakery.counterpartyName());
        assertNull(bakery.valueDate());
    }

    @Test
    void rejectsOtherFormats() {
        final InputStream input = this.getClass().getResourceAsStream("/import/sparkasse-camt-v2.csv");
        final ImportException exception = assertThrows(ImportException.class, () -> this.parser.parse(input));
        assertEquals(ErrorCode.IMPORT_NOT_VR_BANK, exception.getCode());
        assertEquals("The file is not a VR Bank CSV export", exception.getMessage());
    }

    private List<ParsedBooking> parse(final String file) {
        return this.parser.parse(this.getClass().getResourceAsStream("/import/" + file));
    }

    private List<ParsedBooking> parse(final String csv, final Charset charset) {
        return this.parser.parse(new ByteArrayInputStream(csv.getBytes(charset)));
    }
}
