package de.schwabe.finanzminister.testsupport;

import java.nio.charset.Charset;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Builds a synthetic Sparkasse CSV-CAMT V2 export, so calculation tests state their bookings inline.
 */
public final class SparkasseCsv {

    private static final String HEADER = Stream.of("Auftragskonto", "Buchungstag", "Valutadatum", "Buchungstext",
                    "Verwendungszweck", "Glaeubiger ID", "Mandatsreferenz", "Kundenreferenz (End-to-End)",
                    "Sammlerreferenz", "Lastschrift Ursprungsbetrag", "Auslagenersatz Ruecklastschrift",
                    "Beguenstigter/Zahlungspflichtiger", "Kontonummer/IBAN", "BIC (SWIFT-Code)", "Betrag",
                    "Waehrung", "Info")
            .map(SparkasseCsv::quote)
            .collect(Collectors.joining(";"));
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yy");

    private final String ownIban;
    private final List<String> rows = new ArrayList<>();

    public SparkasseCsv(final String ownIban) {
        this.ownIban = ownIban;
    }

    /**
     * Adds a booked transaction whose value date equals the booking date.
     *
     * @param amount German notation, e.g. {@code -1.234,56}
     */
    public SparkasseCsv booked(final String date, final String counterpartyName, final String counterpartyIban,
            final String amount) {
        return this.row(LocalDate.parse(date), LocalDate.parse(date), "ONLINE-UEBERWEISUNG", counterpartyName,
                counterpartyIban, amount, false);
    }

    public SparkasseCsv booked(final String date, final String valueDate, final String bookingText,
            final String counterpartyName, final String counterpartyIban, final String amount) {
        return this.row(LocalDate.parse(date), LocalDate.parse(valueDate), bookingText, counterpartyName,
                counterpartyIban, amount, false);
    }

    public SparkasseCsv pending(final String date, final String counterpartyName, final String counterpartyIban,
            final String amount) {
        return this.row(LocalDate.parse(date), LocalDate.parse(date), "ONLINE-UEBERWEISUNG", counterpartyName,
                counterpartyIban, amount, true);
    }

    private SparkasseCsv row(final LocalDate date, final LocalDate valueDate, final String bookingText,
            final String counterpartyName, final String counterpartyIban, final String amount,
            final boolean pending) {
        this.rows.add(Stream.of(this.ownIban, DATE.format(date), DATE.format(valueDate), bookingText,
                        "Test " + counterpartyName, "", "", "", "", "", "", counterpartyName, counterpartyIban, "",
                        amount, "EUR", pending ? "Umsatz vorgemerkt" : "Umsatz gebucht")
                .map(SparkasseCsv::quote)
                .collect(Collectors.joining(";")));
        return this;
    }

    public byte[] bytes() {
        return Stream.concat(Stream.of(HEADER), this.rows.stream())
                .map(line -> line + "\r\n")
                .collect(Collectors.joining())
                .getBytes(Charset.forName("windows-1252"));
    }

    private static String quote(final String value) {
        return "\"" + value + "\"";
    }
}
