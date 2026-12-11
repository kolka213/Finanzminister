package de.schwabe.finanzminister.portfolio.price;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.IOException;
import java.net.ProxySelector;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Prices from <a href="https://eodhd.com/financial-apis/">EODHD</a>. The free plan allows 20 calls per day; the search and
 * end-of-day endpoints used here cost one call each.
 *
 * <p>A security is found by ISIN with the search API, which also returns the previous close, so the first price
 * of a new holding costs no extra call. Only euro listings are used, preferring Xetra, then Frankfurt, then the
 * other German exchanges.
 */
@ApplicationScoped
public class EodhdPriceProvider implements PriceProvider {

    /** Exchange codes in order of preference; other euro exchanges come after them. */
    static final List<String> PREFERRED_EXCHANGES = List.of("XETRA", "F", "BE", "MU", "STU", "DU", "HM", "HA");

    private static final String EURO = "EUR";
    private static final int SEARCH_LIMIT = 50;
    /** Days of end-of-day prices requested, enough to span holidays. */
    private static final int EOD_DAYS = 10;
    private static final Duration TIMEOUT = Duration.ofSeconds(20);

    private final String baseUrl;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final HttpClient httpClient;

    @Inject
    public EodhdPriceProvider(@ConfigProperty(name = "finanzminister.prices.eodhd.url") final String baseUrl,
            final ObjectMapper objectMapper) {
        this(baseUrl, objectMapper, Clock.systemDefaultZone());
    }

    EodhdPriceProvider(final String baseUrl, final ObjectMapper objectMapper, final Clock clock) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.httpClient = HttpClient.newBuilder()
                .proxy(ProxySelector.getDefault())
                .connectTimeout(TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    @Override
    public PriceProviderType type() {
        return PriceProviderType.EODHD;
    }

    @Override
    public Optional<SymbolMatch> resolve(final String isin, final String apiKey) {
        return this.get("/search/" + this.encode(isin), apiKey, "&limit=" + SEARCH_LIMIT)
                .flatMap(results -> results.valueStream()
                        .filter(result -> isin.equalsIgnoreCase(result.path("ISIN").asString("")))
                        .filter(result -> EURO.equals(result.path("Currency").asString("")))
                        .filter(result -> !result.path("Code").asString("").isBlank()
                                && !result.path("Exchange").asString("").isBlank())
                        .min(Comparator.comparingInt((JsonNode result) -> this.exchangeRank(result.path("Exchange")
                                        .asString("")))
                                .thenComparing(result -> !result.path("isPrimary").asBoolean(false)))
                        .map(result -> new SymbolMatch(
                                result.path("Code").asString("") + "." + result.path("Exchange").asString(""),
                                this.quote(result.path("previousCloseDate"), result.path("previousClose")))));
    }

    @Override
    public Optional<Quote> latestQuote(final String symbol, final String apiKey) {
        final LocalDate from = LocalDate.now(this.clock).minusDays(EOD_DAYS);
        return this.get("/eod/" + this.encode(symbol), apiKey, "&from=" + from)
                .flatMap(rows -> rows.valueStream()
                        .map(row -> this.quote(row.path("date"), row.path("close")))
                        .flatMap(Optional::stream)
                        .max(Comparator.comparing(Quote::date)));
    }

    private int exchangeRank(final String exchange) {
        return Optional.of(PREFERRED_EXCHANGES.indexOf(exchange))
                .filter(index -> index >= 0)
                .orElse(PREFERRED_EXCHANGES.size());
    }

    private Optional<Quote> quote(final JsonNode date, final JsonNode price) {
        return Optional.of(price)
                .filter(JsonNode::isNumber)
                .map(JsonNode::decimalValue)
                .filter(value -> value.signum() > 0)
                .flatMap(value -> this.parseDate(date.asString("")).map(day -> new Quote(day, value)));
    }

    private Optional<LocalDate> parseDate(final String text) {
        try {
            return Optional.of(LocalDate.parse(text));
        } catch (final DateTimeParseException e) {
            return Optional.empty();
        }
    }

    /**
     * Calls an endpoint and returns its JSON array; empty if the provider does not know the security.
     */
    private Optional<JsonNode> get(final String path, final String apiKey, final String parameters) {
        final URI uri = URI.create(this.baseUrl + path + "?api_token=" + this.encode(apiKey) + "&fmt=json"
                + parameters);
        final HttpRequest request = HttpRequest.newBuilder(uri).timeout(TIMEOUT).GET().build();
        final HttpResponse<String> response = this.send(request, path);
        final int status = response.statusCode();
        if (status == 404) {
            return Optional.empty();
        }
        if (status == 401 || status == 403) {
            throw new PriceProviderException(PriceRefreshError.INVALID_KEY, "EODHD rejected the API key");
        }
        if (status == 402 || status == 429) {
            throw new PriceProviderException(PriceRefreshError.LIMIT_REACHED, "EODHD API limit reached");
        }
        if (status != 200) {
            throw new PriceProviderException(PriceRefreshError.UNAVAILABLE,
                    "EODHD answered " + status + " for " + path);
        }
        return Optional.of(this.parse(response.body(), path)).filter(JsonNode::isArray);
    }

    private HttpResponse<String> send(final HttpRequest request, final String path) {
        try {
            return this.httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (final IOException e) {
            // The exception message may contain the URL with the API key, so it is not passed on.
            throw new PriceProviderException(PriceRefreshError.UNAVAILABLE, "EODHD not reachable for " + path);
        } catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PriceProviderException(PriceRefreshError.UNAVAILABLE, "Interrupted calling EODHD");
        }
    }

    private JsonNode parse(final String body, final String path) {
        try {
            return this.objectMapper.readTree(body);
        } catch (final JacksonException e) {
            throw new PriceProviderException(PriceRefreshError.UNAVAILABLE, "EODHD returned no JSON for " + path);
        }
    }

    private String encode(final String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
