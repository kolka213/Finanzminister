package de.schwabe.finanzminister.importer;

import de.schwabe.finanzminister.account.BankFormat;
import de.schwabe.finanzminister.common.ErrorCode;
import jakarta.enterprise.context.ApplicationScoped;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Reads the credit card export of Sparkasse online banking ("Umsätze" of a Mastercard/Visa as CSV).
 * The file uses a semicolon as separator, German amounts, dates like {@code 31.12.26} and is usually
 * Windows-1252 encoded.
 * <p>
 * Card payments carry the merchant in the description and its merchant category code in the column
 * "Gebührenschlüssel"; they become counterparty and MCC so the default MCC rules apply. Lines without a merchant
 * code are bank texts like the monthly settlement from the giro account ("Einzug des Rechnungsbetrages") or the
 * card fee, which become the booking text instead.
 */
@ApplicationScoped
public class SparkasseCreditCardCsvParser implements BookingParser {

    /** Booking text of card payments, which have a merchant instead of a bank text. */
    static final String CARD_PAYMENT = "Kartenumsatz";

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yy");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    @Override
    public BankFormat format() {
        return BankFormat.SPARKASSE_CREDIT_CARD_CSV;
    }

    @Override
    public List<ParsedBooking> parse(final InputStream input) {
        final byte[] content = ParseSupport.readAll(input);
        final CsvReader csvReader = new CsvReader(';', ParseSupport.detectCharset(content));
        final List<CsvReader.Row> rows = csvReader.read(new ByteArrayInputStream(content));
        rows.stream().findFirst()
                .filter(row -> row.hasColumn("Belegdatum") && row.hasColumn("Buchungsbetrag")
                        && row.hasColumn("Transaktionsbeschreibung"))
                .orElseThrow(() -> new ImportException(ErrorCode.IMPORT_NOT_SPARKASSE_CREDIT_CARD));
        return rows.stream().map(this::toBooking).toList();
    }

    private ParsedBooking toBooking(final CsvReader.Row row) {
        final String description = this.collapseWhitespace(row.require("Transaktionsbeschreibung"));
        final Optional<String> merchantCode = row.get("Gebührenschlüssel");
        return ParsedBooking.builder()
                .bookingDate(ParseSupport.date(row.require("Buchungsdatum"), DATE))
                .valueDate(row.get("Belegdatum").map(value -> ParseSupport.date(value, DATE)).orElse(null))
                .amount(ParseSupport.germanAmount(row.require("Buchungsbetrag")))
                .currency(row.get("Buchungswährung").orElse("EUR"))
                .bookingText(merchantCode.map(code -> CARD_PAYMENT).orElse(description))
                .counterpartyName(merchantCode.map(code -> description).orElse(null))
                .mccCode(merchantCode.orElse(null))
                .purpose(this.purpose(row).orElse(null))
                .externalId(row.get("Buchungsreferenz").orElse(null))
                .build();
    }

    /**
     * The additional description plus, for payments in a foreign currency, the original amount and rate.
     */
    private Optional<String> purpose(final CsvReader.Row row) {
        final Optional<String> foreignAmount = row.get("Originalwährung")
                .filter(currency -> !currency.equals(row.get("Buchungswährung").orElse("EUR")))
                .map(currency -> "Originalbetrag " + row.get("Originalbetrag").orElse("?") + " " + currency
                        + row.get("Umrechnungskurs").map(rate -> ", Kurs " + rate).orElse(""));
        final String purpose = Stream.of(row.get("Transaktionsbeschreibung Zusatz").map(this::collapseWhitespace),
                        foreignAmount)
                .flatMap(Optional::stream)
                .collect(Collectors.joining(" · "));
        return Optional.of(purpose).filter(text -> !text.isEmpty());
    }

    private String collapseWhitespace(final String value) {
        return WHITESPACE.matcher(value).replaceAll(" ").strip();
    }
}
