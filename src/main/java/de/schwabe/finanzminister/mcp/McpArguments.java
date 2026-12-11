package de.schwabe.finanzminister.mcp;

import de.schwabe.finanzminister.common.BadRequestMessageException;
import de.schwabe.finanzminister.common.ErrorCode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * Parses and checks tool arguments; invalid values become tool errors with the app's error messages.
 */
final class McpArguments {

    static final int MAX_ITEMS = 200;

    /** Ten years: enough for any report, small enough to keep a call fast. */
    static final int MAX_MONTHS = 120;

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
     * A month range whose start is not after its end and that spans at most {@link #MAX_MONTHS} months.
     */
    static YearMonth[] monthRange(final String from, final String to) {
        final YearMonth start = McpArguments.month(from);
        final YearMonth end = McpArguments.month(to);
        final YearMonth[] range = Optional.of(new YearMonth[] {start, end})
                .filter(months -> !months[0].isAfter(months[1]))
                .orElseThrow(() -> new BadRequestMessageException(ErrorCode.INVALID_DATE));
        return Optional.of(range)
                .filter(months -> ChronoUnit.MONTHS.between(months[0], months[1]) < MAX_MONTHS)
                .orElseThrow(() -> new BadRequestMessageException(ErrorCode.TOO_MANY_MONTHS));
    }

    static List<Long> ids(final List<Long> ids) {
        final List<Long> checked = Optional.of(ids)
                .filter(list -> list.stream().allMatch(Objects::nonNull))
                .orElseThrow(() -> new BadRequestMessageException(ErrorCode.EMPTY_ID));
        return Optional.of(checked)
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
