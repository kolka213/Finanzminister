package de.finanzminister.rule;

import de.finanzminister.booking.Booking;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Prüft, ob eine Regel auf einen Umsatz passt. Vergleiche ignorieren Groß- und Kleinschreibung.
 */
public final class RuleMatcher {

    private final Map<String, Optional<Pattern>> patternCache = new ConcurrentHashMap<>();

    public Optional<CategoryRule> firstMatch(final List<CategoryRule> rules, final Booking booking) {
        return rules.stream()
                .filter(rule -> this.matches(rule, booking))
                .findFirst();
    }

    public boolean matches(final CategoryRule rule, final Booking booking) {
        return this.valueOf(rule.getField(), booking)
                .map(value -> this.matchesValue(rule, value))
                .orElse(false);
    }

    private boolean matchesValue(final CategoryRule rule, final String value) {
        final String normalizedValue = value.toLowerCase(Locale.ROOT);
        final String normalizedPattern = rule.getPattern().toLowerCase(Locale.ROOT);
        return switch (rule.getMatchType()) {
            case EQUALS -> normalizedValue.equals(normalizedPattern);
            case CONTAINS -> normalizedValue.contains(normalizedPattern);
            case REGEX -> this.compiled(rule.getPattern())
                    .map(pattern -> pattern.matcher(value).find())
                    .orElse(false);
        };
    }

    private Optional<Pattern> compiled(final String regex) {
        return this.patternCache.computeIfAbsent(regex, RuleMatcher::compile);
    }

    private static Optional<Pattern> compile(final String regex) {
        try {
            return Optional.of(Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
        } catch (final PatternSyntaxException e) {
            return Optional.empty();
        }
    }

    private Optional<String> valueOf(final RuleField field, final Booking booking) {
        return switch (field) {
            case COUNTERPARTY_NAME -> booking.getCounterpartyName();
            case COUNTERPARTY_IBAN -> booking.getCounterpartyIban();
            case PURPOSE -> booking.getPurpose();
            case BOOKING_TEXT -> booking.getBookingText();
            case CREDITOR_ID -> booking.getCreditorId();
            case MCC_CODE -> booking.getMccCode();
        };
    }
}
