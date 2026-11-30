package de.finanzminister.importer;

import de.finanzminister.account.BankFormat;
import de.finanzminister.booking.BookingStatus;
import jakarta.enterprise.context.ApplicationScoped;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Liest den Export "Excel (CSV-CAMT V2)" von Sparkassen, z. B. der Ospa.
 * Die Datei ist in Windows-1252 kodiert und nutzt Semikolon als Trennzeichen.
 */
@ApplicationScoped
public class SparkasseCsvParser implements BookingParser {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yy");
    private static final String PENDING_MARKER = "vorgemerkt";

    private final CsvReader csvReader = new CsvReader(';', Charset.forName("windows-1252"));

    @Override
    public BankFormat format() {
        return BankFormat.SPARKASSE_CSV_CAMT_V2;
    }

    @Override
    public List<ParsedBooking> parse(final InputStream input) {
        final List<CsvReader.Row> rows = this.csvReader.read(input);
        rows.stream().findFirst()
                .filter(row -> row.hasColumn("Buchungstag") && row.hasColumn("Betrag"))
                .orElseThrow(() -> new ImportException(
                        "Die Datei ist kein Sparkassen-Export im Format CSV-CAMT V2"));
        return rows.stream().map(this::toBooking).toList();
    }

    private ParsedBooking toBooking(final CsvReader.Row row) {
        return ParsedBooking.builder()
                .bookingDate(ParseSupport.date(row.require("Buchungstag"), DATE))
                .valueDate(row.get("Valutadatum").map(value -> ParseSupport.date(value, DATE)).orElse(null))
                .amount(ParseSupport.germanAmount(row.require("Betrag")))
                .currency(row.get("Waehrung").orElse("EUR"))
                .bookingText(row.get("Buchungstext").orElse(null))
                .purpose(row.get("Verwendungszweck").orElse(null))
                .counterpartyName(row.get("Beguenstigter/Zahlungspflichtiger").orElse(null))
                .counterpartyIban(row.get("Kontonummer/IBAN").flatMap(ParseSupport::iban).orElse(null))
                .counterpartyBic(row.get("BIC (SWIFT-Code)").flatMap(ParseSupport::bic).orElse(null))
                .creditorId(row.get("Glaeubiger ID").orElse(null))
                .mandateReference(row.get("Mandatsreferenz").orElse(null))
                .endToEndReference(row.get("Kundenreferenz (End-to-End)").orElse(null))
                .status(row.get("Info")
                        .filter(info -> info.contains(PENDING_MARKER))
                        .map(info -> BookingStatus.PENDING)
                        .orElse(BookingStatus.BOOKED))
                .build();
    }
}
