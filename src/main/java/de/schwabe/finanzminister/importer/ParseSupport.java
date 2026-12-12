package de.schwabe.finanzminister.importer;

import de.schwabe.finanzminister.common.ErrorCode;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Helper functions for reading amounts, dates and account details from bank exports.
 */
public final class ParseSupport {

    private static final Pattern IBAN = Pattern.compile("^[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}$");
    private static final Pattern BIC = Pattern.compile("^[A-Z]{6}[A-Z0-9]{2}([A-Z0-9]{3})?$");

    private static final Charset WINDOWS_1252 = Charset.forName("windows-1252");

    private ParseSupport() {
    }

    public static byte[] readAll(final InputStream input) {
        try (InputStream stream = input) {
            return stream.readAllBytes();
        } catch (final IOException e) {
            throw new ImportException(ErrorCode.IMPORT_UNREADABLE_FILE, Map.of(), e);
        }
    }

    /**
     * UTF-8 if the content is valid UTF-8, otherwise Windows-1252 as used by older German bank exports.
     */
    public static Charset detectCharset(final byte[] content) {
        try {
            StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(content));
            return StandardCharsets.UTF_8;
        } catch (final CharacterCodingException e) {
            return WINDOWS_1252;
        }
    }

    /**
     * Parses a German-formatted amount like {@code -1.234,56}.
     */
    public static BigDecimal germanAmount(final String raw) {
        return decimal(raw.replace(".", "").replace(',', '.'));
    }

    /**
     * Parses an amount with a dot as decimal separator like {@code -45.520000}.
     */
    public static BigDecimal decimal(final String raw) {
        try {
            return new BigDecimal(raw.strip()).setScale(2, RoundingMode.HALF_UP);
        } catch (final NumberFormatException e) {
            throw new ImportException(ErrorCode.IMPORT_INVALID_AMOUNT, Map.of("value", raw), e);
        }
    }

    /**
     * Parses a share quantity or unit price with a dot as decimal separator like {@code 0.123456}, keeping its
     * precision up to {@code maxScale} decimals. Rounding it to cents would leave residual shares when fractional
     * savings plan purchases are summed up and sold.
     */
    public static BigDecimal exactDecimal(final String raw, final int maxScale) {
        try {
            final BigDecimal value = new BigDecimal(raw.strip());
            return value.scale() > maxScale ? value.setScale(maxScale, RoundingMode.HALF_UP) : value;
        } catch (final NumberFormatException e) {
            throw new ImportException(ErrorCode.IMPORT_INVALID_AMOUNT, Map.of("value", raw), e);
        }
    }

    public static LocalDate date(final String raw, final DateTimeFormatter formatter) {
        try {
            return LocalDate.parse(raw.strip(), formatter);
        } catch (final DateTimeParseException e) {
            throw new ImportException(ErrorCode.IMPORT_INVALID_DATE, Map.of("value", raw), e);
        }
    }

    public static Optional<String> iban(final String raw) {
        return Optional.ofNullable(raw)
                .map(value -> value.replace(" ", "").toUpperCase(Locale.ROOT))
                .filter(value -> IBAN.matcher(value).matches());
    }

    public static Optional<String> bic(final String raw) {
        return Optional.ofNullable(raw)
                .map(value -> value.strip().toUpperCase(Locale.ROOT))
                .filter(value -> BIC.matcher(value).matches());
    }

    /**
     * Truncates text to the column width in the database.
     */
    public static String truncate(final String value, final int maxLength) {
        return Optional.ofNullable(value)
                .map(text -> text.length() <= maxLength ? text : text.substring(0, maxLength))
                .orElse(null);
    }
}
