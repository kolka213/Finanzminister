package de.schwabe.finanzminister.importer;

import de.schwabe.finanzminister.account.BankFormat;
import de.schwabe.finanzminister.booking.BookingStatus;
import de.schwabe.finanzminister.common.ErrorCode;
import jakarta.enterprise.context.ApplicationScoped;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.Set;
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
    private static final Pattern QUANTITY = Pattern.compile("quantity:\\s*([0-9]+(?:[.,][0-9]+)?)");
    private static final Pattern ISIN = Pattern.compile("[A-Z]{2}[A-Z0-9]{9}[0-9]");
    private static final String TRADING = "TRADING";
    private static final String SELL = "SELL";
    private static final Set<String> TRADE_TYPES = Set.of("BUY", SELL);
    private static final int PRICE_SCALE = 6;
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
                .securityTrade(this.securityTrade(row).orElse(null))
                .build();
    }

    /**
     * Buys and sells (including savings plan executions) carry the security; the quantity comes from the
     * {@code shares} column or, in older exports, from the description ("..., quantity: 3.5"). The type decides
     * the direction, whatever sign the export gives the shares, and quantities keep all their decimals so that
     * a sale of all fractional savings plan shares closes the position exactly.
     */
    private Optional<ParsedBooking.SecurityTrade> securityTrade(final CsvReader.Row row) {
        final Optional<String> type = row.get("type").map(String::strip).filter(TRADE_TYPES::contains);
        final Optional<String> isin = row.get("symbol").map(String::strip).filter(ISIN.asMatchPredicate());
        return row.get("category")
                .map(String::strip)
                .filter(TRADING::equals)
                .flatMap(category -> type)
                .flatMap(tradeType -> isin.flatMap(symbol -> this.quantity(row)
                        .map(BigDecimal::abs)
                        .filter(quantity -> quantity.signum() > 0)
                        .map(quantity -> new ParsedBooking.SecurityTrade(symbol, row.get("name").orElse(symbol),
                                SELL.equals(tradeType) ? quantity.negate() : quantity,
                                this.unitPrice(row, quantity).orElse(null)))));
    }

    private Optional<BigDecimal> quantity(final CsvReader.Row row) {
        return row.get("shares").map(shares -> ParseSupport.exactDecimal(shares, PRICE_SCALE))
                .filter(shares -> shares.signum() != 0)
                .or(() -> row.get("description")
                        .map(QUANTITY::matcher)
                        .filter(Matcher::find)
                        .map(matcher -> ParseSupport.exactDecimal(matcher.group(1).replace(',', '.'),
                                PRICE_SCALE)));
    }

    /**
     * The execution price, otherwise the traded amount (without fees and taxes) per share.
     */
    private Optional<BigDecimal> unitPrice(final CsvReader.Row row, final BigDecimal quantity) {
        return row.get("price").map(price -> ParseSupport.exactDecimal(price, PRICE_SCALE))
                .map(BigDecimal::abs)
                .filter(price -> price.signum() > 0)
                .or(() -> row.get("amount").map(ParseSupport::decimal)
                        .map(amount -> amount.abs().divide(quantity, PRICE_SCALE, RoundingMode.HALF_UP)));
    }
}
