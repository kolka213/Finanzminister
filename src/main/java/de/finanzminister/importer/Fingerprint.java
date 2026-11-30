package de.finanzminister.importer;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Erzeugt einen stabilen Schlüssel pro Umsatz, damit ein erneuter Import keine Duplikate anlegt.
 */
public final class Fingerprint {

    private Fingerprint() {
    }

    /**
     * Liefert die ID der Bank, falls vorhanden, sonst einen Hash über die Umsatzdaten.
     * Gleiche Umsätze innerhalb einer Datei werden über {@code occurrence} unterschieden.
     */
    public static String of(final ParsedBooking booking, final int occurrence) {
        return booking.externalIdOptional()
                .map(id -> "id:" + id)
                .orElseGet(() -> sha256(baseOf(booking) + "#" + occurrence));
    }

    public static String baseOf(final ParsedBooking booking) {
        return Stream.of(booking.bookingDate(), booking.valueDate(), booking.amount().toPlainString(),
                        booking.counterpartyName(), booking.counterpartyIban(), booking.purpose(),
                        booking.endToEndReference(), booking.status())
                .map(value -> Objects.toString(value, ""))
                .collect(Collectors.joining("|"));
    }

    private static String sha256(final String value) {
        try {
            final MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (final NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
