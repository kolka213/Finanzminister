package de.schwabe.finanzminister.mcp;

import de.schwabe.finanzminister.common.BadRequestMessageException;
import de.schwabe.finanzminister.common.ErrorCode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Parses and checks tool arguments; invalid values become tool errors with the app's error messages.
 */
final class McpArguments {

    static final int MAX_ITEMS = 200;

    private McpArguments() {
    }

    static LocalDate date(final String value) {
        return McpArguments.parse(value, LocalDate::parse);
    }

    static YearMonth month(final String value) {
        return McpArguments.parse(value, YearMonth::parse);
    }

    static Optional<LocalDate> optionalDate(final Optional<String> value) {
        return value.filter(text -> !text.isBlank()).map(McpArguments::date);
    }

    /**
     * A month range whose start is not after its end.
     */
    static YearMonth[] monthRange(final String from, final String to) {
        final YearMonth start = McpArguments.month(from);
        final YearMonth end = McpArguments.month(to);
        return Optional.of(new YearMonth[] {start, end})
                .filter(range -> !range[0].isAfter(range[1]))
                .orElseThrow(() -> new BadRequestMessageException(ErrorCode.INVALID_DATE));
    }

    static List<Long> ids(final List<Long> ids) {
        return Optional.of(ids)
                .filter(list -> list.size() <= MAX_ITEMS)
                .orElseThrow(() -> new BadRequestMessageException(ErrorCode.TOO_MANY_IDS));
    }

    private static <T> T parse(final String value, final Function<String, T> parser) {
        try {
            return parser.apply(value.strip());
        } catch (final DateTimeParseException e) {
            throw new BadRequestMessageException(ErrorCode.INVALID_DATE);
        }
    }
}
