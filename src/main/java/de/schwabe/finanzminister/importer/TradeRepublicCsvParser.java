package de.schwabe.finanzminister.importer;

import de.schwabe.finanzminister.account.BankFormat;
import de.schwabe.finanzminister.booking.BookingStatus;
import de.schwabe.finanzminister.common.ErrorCode;
import jakarta.enterprise.context.ApplicationScoped;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Reads the Trade Republic transaction export (CSV, UTF-8, comma as separator).
 * Securities purchases and sales are taken over as cash movements of the clearing account,
 * including fees and taxes.
 */
@ApplicationScoped
public class TradeRepublicCsvParser implements BookingParser {

    private static final Pattern TRANSFER_PARTY = Pattern.compile(
            "(?:from|for|to)\\s+(.+?)\\s+\\(([A-Z]{2}[0-9]{2}[A-Z0-9]{11,30})\\)\\s*$");
    private static final Pattern TOP_UP_IBAN = Pattern.compile("Top up with ([A-Z]{2}[0-9]{2}[A-Z0-9]{11,30})");

    private final CsvReader csvReader = new CsvReader(',', StandardCharsets.UTF_8);

    @Override
    public BankFormat format() {
        return BankFormat.TRADE_REPUBLIC_CSV;
    }

    @Override
    public List<ParsedBooking> parse(final InputStream input) {
        final List<CsvReader.Row> rows = this.csvReader.read(input);
        rows.stream().findFirst()
                .filter(row -> row.hasColumn("transaction_id") && row.hasColumn("amount"))
                .orElseThrow(() -> new ImportException(ErrorCode.IMPORT_NOT_TRADE_REPUBLIC));
        return rows.stream().map(this::toBooking).toList();
    }

    private ParsedBooking toBooking(final CsvReader.Row row) {
        final String description = row.get("description").orElse("");
        final Optional<Matcher> transferParty = Optional.of(TRANSFER_PARTY.matcher(description))
                .filter(Matcher::find);
        final Optional<String> topUpIban = Optional.of(TOP_UP_IBAN.matcher(description))
                .filter(Matcher::find)
                .map(matcher -> matcher.group(1));
        final BigDecimal total = Stream.of("amount", "fee", "tax")
                .map(row::get)
                .flatMap(Optional::stream)
                .map(ParseSupport::decimal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return ParsedBooking.builder()
                .bookingDate(ParseSupport.date(row.require("date"), DateTimeFormatter.ISO_LOCAL_DATE))
                .amount(total)
                .currency(row.get("currency").orElse("EUR"))
                .bookingText(row.get("type").orElse(null))
                .purpose(description.isBlank() ? null : description.strip())
                .counterpartyName(transferParty.map(matcher -> matcher.group(1))
                        .or(() -> row.get("counterparty_name"))
                        .or(() -> row.get("name"))
                        .orElse(null))
                .counterpartyIban(transferParty.map(matcher -> matcher.group(2))
                        .or(() -> topUpIban)
                        .or(() -> row.get("counterparty_iban").flatMap(ParseSupport::iban))
                        .orElse(null))
                .endToEndReference(row.get("payment_reference").orElse(null))
                .mccCode(row.get("mcc_code").orElse(null))
                .status(BookingStatus.BOOKED)
                .externalId(row.require("transaction_id"))
                .build();
    }
}
