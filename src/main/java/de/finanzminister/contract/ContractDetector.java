package de.finanzminister.contract;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Erkennt Verträge und Abos in Abbuchungen.
 *
 * <p>Abbuchungen werden nach Lastschriftmandat, Händler bei Zahlungsdiensten oder Empfänger gruppiert.
 * Eine Gruppe gilt als Vertrag, wenn sie mindestens drei Zahlungen in einem regelmäßigen Abstand enthält.
 * Ohne Lastschriftmandat müssen außerdem die Beträge nahezu gleich sein, damit z. B. Einkäufe im selben
 * Supermarkt nicht als Vertrag erkannt werden.
 */
public final class ContractDetector {

    static final int MIN_PAYMENTS = 3;
    private static final double REGULAR_SHARE = 0.75;
    private static final BigDecimal AMOUNT_TOLERANCE = new BigDecimal("0.15");

    private static final Pattern PAYMENT_PROVIDER = Pattern.compile(
            "(paypal|klarna|sofort|stripe|adyen|mollie)", Pattern.CASE_INSENSITIVE);
    private static final Pattern MERCHANT = Pattern.compile("Ihr Einkauf bei (.+?)\\s*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern NOISE = Pattern.compile("[^a-zäöüß ]");

    public List<ContractCandidate> detect(final List<Payment> payments) {
        final Map<String, List<Map.Entry<GroupKey, Payment>>> groups = payments.stream()
                .filter(payment -> payment.amount().signum() < 0)
                .map(payment -> this.keyOf(payment).map(key -> Map.entry(key, payment)))
                .flatMap(Optional::stream)
                .collect(Collectors.groupingBy(entry -> entry.getKey().value()));
        return groups.values().stream()
                .map(entries -> this.analyse(entries.get(entries.size() - 1).getKey(),
                        entries.stream().map(Map.Entry::getValue).toList()))
                .flatMap(Optional::stream)
                .sorted(Comparator.comparing(ContractCandidate::name))
                .toList();
    }

    private Optional<ContractCandidate> analyse(final GroupKey key, final List<Payment> group) {
        final List<Payment> sorted = group.stream()
                .sorted(Comparator.comparing(Payment::date).thenComparing(Payment::bookingId))
                .toList();
        if (sorted.size() < MIN_PAYMENTS) {
            return Optional.empty();
        }
        final List<Long> gaps = IntStream.range(1, sorted.size())
                .mapToObj(index -> ChronoUnit.DAYS.between(sorted.get(index - 1).date(), sorted.get(index).date()))
                .filter(days -> days > 0)
                .toList();
        if (gaps.size() < MIN_PAYMENTS - 1) {
            return Optional.empty();
        }
        return BillingInterval.forGap(median(gaps))
                .filter(interval -> gaps.stream().filter(interval::fits).count() >= REGULAR_SHARE * gaps.size())
                .filter(interval -> key.mandateBased() || this.amountsStable(sorted))
                .map(interval -> this.toCandidate(key, sorted, interval));
    }

    private ContractCandidate toCandidate(final GroupKey key, final List<Payment> sorted,
            final BillingInterval interval) {
        final Payment latest = sorted.get(sorted.size() - 1);
        final Optional<Long> category = sorted.stream()
                .map(Payment::categoryIdOptional)
                .flatMap(Optional::stream)
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                .entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey);
        return new ContractCandidate(key.value(), key.displayName(), interval, latest.amount().abs(),
                sorted.get(0).date(), latest.date(), sorted.stream().map(Payment::bookingId).toList(), category,
                latest.counterpartyNameOptional(), latest.creditorIdOptional(), latest.mandateReferenceOptional());
    }

    private boolean amountsStable(final List<Payment> payments) {
        final List<BigDecimal> amounts = payments.stream().map(payment -> payment.amount().abs()).sorted().toList();
        final BigDecimal median = amounts.get(amounts.size() / 2);
        final BigDecimal tolerance = median.multiply(AMOUNT_TOLERANCE);
        return amounts.stream().allMatch(amount -> amount.subtract(median).abs().compareTo(tolerance) <= 0);
    }

    private Optional<GroupKey> keyOf(final Payment payment) {
        final boolean viaProvider = payment.counterpartyNameOptional()
                .map(name -> PAYMENT_PROVIDER.matcher(name).find())
                .orElse(false);
        if (viaProvider) {
            return payment.purposeOptional()
                    .map(MERCHANT::matcher)
                    .filter(Matcher::find)
                    .map(matcher -> matcher.group(1).strip())
                    .map(merchant -> new GroupKey("P:" + merchant.toLowerCase(Locale.ROOT), merchant, false));
        }
        final String displayName = payment.counterpartyNameOptional().orElse("Unbekannt");
        final Optional<GroupKey> mandateKey = payment.creditorIdOptional()
                .map(creditor -> "M:" + creditor + "|" + payment.mandateReferenceOptional().orElse(""))
                .map(value -> new GroupKey(value, displayName, true));
        return mandateKey.or(() -> payment.counterpartyNameOptional()
                .map(name -> NOISE.matcher(name.toLowerCase(Locale.ROOT)).replaceAll(" ").replaceAll("\\s+", " ").strip())
                .filter(normalized -> !normalized.isEmpty())
                .map(normalized -> new GroupKey(
                        "N:" + normalized + "|" + Optional.ofNullable(payment.counterpartyIban()).orElse(""),
                        displayName, false)));
    }

    private static long median(final List<Long> values) {
        final List<Long> sorted = values.stream().sorted().toList();
        return sorted.get(sorted.size() / 2);
    }

    private record GroupKey(String value, String displayName, boolean mandateBased) {
    }
}
