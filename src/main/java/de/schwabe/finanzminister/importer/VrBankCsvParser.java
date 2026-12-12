package de.schwabe.finanzminister.importer;

import de.schwabe.finanzminister.account.BankFormat;
import de.schwabe.finanzminister.common.ErrorCode;
import jakarta.enterprise.context.ApplicationScoped;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the CSV export of Volks- und Raiffeisenbanken (VR Bank online banking, "Umsätze" as CSV).
 * The file uses a semicolon as separator, German amounts and dates like {@code 31.12.2026}.
 * Current exports are UTF-8 with BOM; older ones are Windows-1252, so the encoding is detected.
 * <p>
 * The SEPA details the bank appends to the purpose ({@code EREF:}, {@code MREF:}, {@code CRED:},
 * {@code IBAN:}, {@code BIC:} ...) are removed from the purpose; the end-to-end reference is kept separately.
 */
@ApplicationScoped
public class VrBankCsvParser implements BookingParser {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final Pattern SEPA_TAG = Pattern.compile("\\b(?:EREF|MREF|CRED|IBAN|BIC|ABWA|ABWE|KREF|SVWZ|TAN\\d?):");
    private static final Pattern END_TO_END = Pattern.compile("\\bEREF:\\s*(.*?)\\s*(?=" + SEPA_TAG.pattern() + "|$)");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    private static final String NOT_PROVIDED = "NOTPROVIDED";

    @Override
    public BankFormat format() {
        return BankFormat.VR_BANK_CSV;
    }

    @Override
    public List<ParsedBooking> parse(final InputStream input) {
        final byte[] content = ParseSupport.readAll(input);
        final CsvReader csvReader = new CsvReader(';', ParseSupport.detectCharset(content));
        final List<CsvReader.Row> rows = csvReader.read(new ByteArrayInputStream(content));
        rows.stream().findFirst()
                .filter(row -> row.hasColumn("Buchungstag") && row.hasColumn("Betrag")
                        && row.hasColumn("Name Zahlungsbeteiligter"))
                .orElseThrow(() -> new ImportException(ErrorCode.IMPORT_NOT_VR_BANK));
        return rows.stream().map(this::toBooking).toList();
    }

    private ParsedBooking toBooking(final CsvReader.Row row) {
        final Optional<String> rawPurpose = row.get("Verwendungszweck").map(this::collapseWhitespace);
        return ParsedBooking.builder()
                .bookingDate(ParseSupport.date(row.require("Buchungstag"), DATE))
                .valueDate(row.get("Valutadatum").map(value -> ParseSupport.date(value, DATE)).orElse(null))
                .amount(ParseSupport.germanAmount(row.require("Betrag")))
                .currency(row.get("Waehrung").orElse("EUR"))
                .bookingText(row.get("Buchungstext").orElse(null))
                .purpose(rawPurpose.flatMap(this::withoutSepaTags).orElse(null))
                .counterpartyName(row.get("Name Zahlungsbeteiligter").orElse(null))
                .counterpartyIban(row.get("IBAN Zahlungsbeteiligter").flatMap(ParseSupport::iban).orElse(null))
                .counterpartyBic(row.get("BIC (SWIFT-Code) Zahlungsbeteiligter").flatMap(ParseSupport::bic)
                        .orElse(null))
                .creditorId(row.get("Glaeubiger ID").orElse(null))
                .mandateReference(row.get("Mandatsreferenz").orElse(null))
                .endToEndReference(rawPurpose.flatMap(this::endToEndReference).orElse(null))
                .build();
    }

    /**
     * Returns the free text of the purpose, i.e. everything before the first SEPA tag.
     */
    private Optional<String> withoutSepaTags(final String purpose) {
        final Matcher matcher = SEPA_TAG.matcher(purpose);
        return Optional.of(matcher.find() ? purpose.substring(0, matcher.start()) : purpose)
                .map(String::strip)
                .filter(text -> !text.isEmpty());
    }

    private Optional<String> endToEndReference(final String purpose) {
        return Optional.of(END_TO_END.matcher(purpose))
                .filter(Matcher::find)
                .map(matcher -> matcher.group(1))
                .filter(reference -> !reference.isEmpty() && !NOT_PROVIDED.equals(reference));
    }

    private String collapseWhitespace(final String value) {
        return WHITESPACE.matcher(value).replaceAll(" ").strip();
    }
}
