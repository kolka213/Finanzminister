package de.finanzminister.rule;

import de.finanzminister.booking.Booking;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Leitet aus einem manuell kategorisierten Umsatz eine passende Regel ab.
 * Bei Zahlungsdienstleistern wie PayPal zählt der Händler im Verwendungszweck, nicht der Empfänger.
 */
public record RuleSuggestion(RuleField field, MatchType matchType, String pattern) {

    private static final Pattern PAYMENT_PROVIDER = Pattern.compile(
            "(paypal|klarna|sofort|stripe|adyen|mollie|amazon payments)", Pattern.CASE_INSENSITIVE);
    private static final Pattern MERCHANT = Pattern.compile("Ihr Einkauf bei (.+?)\\s*$", Pattern.CASE_INSENSITIVE);

    public static Optional<RuleSuggestion> forBooking(final Booking booking) {
        final boolean viaPaymentProvider = booking.getCounterpartyName()
                .map(name -> PAYMENT_PROVIDER.matcher(name).find())
                .orElse(false);
        if (viaPaymentProvider) {
            return booking.getPurpose()
                    .map(MERCHANT::matcher)
                    .filter(Matcher::find)
                    .map(matcher -> new RuleSuggestion(RuleField.PURPOSE, MatchType.CONTAINS,
                            "Ihr Einkauf bei " + matcher.group(1)));
        }
        return booking.getCounterpartyName()
                .map(String::strip)
                .filter(name -> !name.isEmpty())
                .map(name -> new RuleSuggestion(RuleField.COUNTERPARTY_NAME, MatchType.EQUALS, name));
    }
}
