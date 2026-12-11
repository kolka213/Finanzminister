package de.schwabe.finanzminister.portfolio.price;

import de.schwabe.finanzminister.common.BadRequestMessageException;
import de.schwabe.finanzminister.common.ErrorCode;
import de.schwabe.finanzminister.portfolio.PortfolioService;
import de.schwabe.finanzminister.portfolio.PriceSource;
import de.schwabe.finanzminister.portfolio.SecurityPrice;
import de.schwabe.finanzminister.portfolio.SecurityPriceRepository;
import de.schwabe.finanzminister.user.User;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import java.util.regex.Pattern;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Fetches the latest closing prices of the held securities from each user's market data provider, once a day
 * and on demand.
 *
 * <p>Free API plans allow only a few calls per day (EODHD: 20), so a refresh makes at most
 * {@code finanzminister.prices.max-calls-per-refresh} calls, skips prices fetched in the last
 * {@link #FRESH_FOR} and starts with the prices that were fetched longest ago; holdings left over are
 * refreshed next time. Symbols are cached per ISIN, so a security usually costs one call per refresh.
 * The user's own prices are never overwritten.
 */
@ApplicationScoped
public class PriceRefreshService {

    /** A market price fetched this recently is not fetched again. */
    static final Duration FRESH_FOR = Duration.ofHours(12);
    /** An ISIN the provider did not know is looked up again after this time. */
    static final Duration RETRY_UNKNOWN_AFTER = Duration.ofDays(30);

    private static final Logger LOG = Logger.getLogger(PriceRefreshService.class);
    private static final Pattern ISIN = Pattern.compile("[A-Z]{2}[A-Z0-9]{9}[0-9]");

    private final PriceProviderSettingRepository settingRepository;
    private final SecuritySymbolRepository symbolRepository;
    private final SecurityPriceRepository priceRepository;
    private final PortfolioService portfolioService;
    private final Instance<PriceProvider> providers;
    private final int maxCalls;
    private final ReentrantLock lock = new ReentrantLock();

    public PriceRefreshService(final PriceProviderSettingRepository settingRepository,
            final SecuritySymbolRepository symbolRepository, final SecurityPriceRepository priceRepository,
            final PortfolioService portfolioService, final Instance<PriceProvider> providers,
            @ConfigProperty(name = "finanzminister.prices.max-calls-per-refresh") final int maxCalls) {
        this.settingRepository = settingRepository;
        this.symbolRepository = symbolRepository;
        this.priceRepository = priceRepository;
        this.portfolioService = portfolioService;
        this.providers = providers;
        this.maxCalls = maxCalls;
    }

    /**
     * Daily refresh for every user with a provider. One user's failure does not stop the others.
     */
    @Scheduled(identity = "price-refresh", cron = "{finanzminister.prices.refresh-cron}",
            concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void refreshAll() {
        QuarkusTransaction.requiringNew().call(this.settingRepository::listUserIds).forEach(userId -> {
            try {
                final PriceRefreshResult result = this.refresh(userId);
                LOG.infof("Price refresh for user %d: %d updated, %d not found, %d remaining, error %s", userId,
                        result.updated(), result.notFound(), result.remaining(), result.error());
            } catch (final RuntimeException e) {
                LOG.errorf(e, "Price refresh for user %d failed", userId);
            }
        });
    }

    /**
     * Fetches the prices of the user's holdings, within the call budget.
     *
     * @throws BadRequestMessageException if the user has no provider configured
     */
    public PriceRefreshResult refresh(final long userId) {
        // One refresh at a time: a manual refresh during the daily run (or a double click) would otherwise fetch
        // the same prices twice and insert the same symbol or price row concurrently.
        this.lock.lock();
        try {
            return this.refreshLocked(userId);
        } finally {
            this.lock.unlock();
        }
    }

    private PriceRefreshResult refreshLocked(final long userId) {
        final Credentials credentials = QuarkusTransaction.requiringNew()
                .call(() -> this.settingRepository.findByUser(userId)
                        .map(setting -> new Credentials(setting.getProvider(), setting.getApiKey())))
                .orElseThrow(() -> new BadRequestMessageException(ErrorCode.PRICE_PROVIDER_NOT_CONFIGURED));
        final PriceProvider provider = this.providers.stream()
                .filter(candidate -> candidate.type() == credentials.provider())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No PriceProvider bean for " + credentials.provider()));
        final OffsetDateTime now = OffsetDateTime.now();
        final List<String> due = QuarkusTransaction.requiringNew().call(() -> {
            final Map<String, OffsetDateTime> lastFetched = this.priceRepository.lastFetchedByIsin(userId);
            return this.portfolioService.heldIsins(userId).stream()
                    .filter(isin -> ISIN.matcher(isin).matches())
                    .filter(isin -> Optional.ofNullable(lastFetched.get(isin))
                            .map(fetched -> fetched.isBefore(now.minus(FRESH_FOR)))
                            .orElse(true))
                    .sorted(Comparator.comparing((String isin) -> Optional.ofNullable(lastFetched.get(isin))
                            .orElse(OffsetDateTime.MIN)).thenComparing(Comparator.naturalOrder()))
                    .toList();
        });
        final Run run = new Run(provider, credentials.apiKey(), userId, now);
        // collect, not count(): count() may skip the pipeline
        due.stream().takeWhile(run::fetch).collect(Collectors.counting());
        final PriceRefreshResult result = new PriceRefreshResult(run.updated, run.notFound,
                due.size() - run.processed, run.error.orElse(null));
        QuarkusTransaction.requiringNew().run(() -> this.settingRepository.findByUser(userId)
                .ifPresent(setting -> setting.refreshed(now, run.error)));
        return result;
    }

    private void saveSymbol(final PriceProviderType provider, final String isin, final Optional<String> symbol,
            final OffsetDateTime now) {
        QuarkusTransaction.requiringNew().run(() -> this.symbolRepository.findByIsin(provider, isin)
                .ifPresentOrElse(cached -> cached.resolved(symbol, now),
                        () -> this.symbolRepository.persist(new SecuritySymbol(provider, isin, symbol, now))));
    }

    /**
     * Stores a market price for its trading day; the user's own price of that day is kept.
     */
    private void saveMarketPrice(final long userId, final String isin, final Quote quote, final OffsetDateTime now) {
        QuarkusTransaction.requiringNew().run(() -> this.priceRepository.findByDate(userId, isin, quote.date())
                .ifPresentOrElse(existing -> Optional.of(existing)
                                .filter(price -> price.getSource() == PriceSource.MARKET)
                                .ifPresent(price -> price.updateMarket(quote.price(), now)),
                        () -> this.priceRepository.persist(SecurityPrice.market(
                                this.priceRepository.getEntityManager().getReference(User.class, userId), isin,
                                quote.date(), quote.price(), now))));
    }

    private record Credentials(PriceProviderType provider, String apiKey) {
    }

    /**
     * State of one refresh: the calls made so far and what came of them.
     */
    private final class Run {

        private final PriceProvider provider;
        private final String apiKey;
        private final long userId;
        private final OffsetDateTime now;
        private int calls;
        private int processed;
        private int updated;
        private int notFound;
        private Optional<PriceRefreshError> error = Optional.empty();

        private Run(final PriceProvider provider, final String apiKey, final long userId,
                final OffsetDateTime now) {
            this.provider = provider;
            this.apiKey = apiKey;
            this.userId = userId;
            this.now = now;
        }

        /**
         * Fetches the price of one security.
         *
         * @return whether the refresh can go on with the next one
         */
        boolean fetch(final String isin) {
            try {
                final Optional<SecuritySymbol> cached = QuarkusTransaction.requiringNew()
                        .call(() -> PriceRefreshService.this.symbolRepository.findByIsin(this.provider.type(),
                                isin));
                final boolean usable = cached
                        .map(symbol -> symbol.getSymbol().isPresent()
                                || symbol.getResolvedAt().isAfter(this.now.minus(RETRY_UNKNOWN_AFTER)))
                        .orElse(false);
                if (usable) {
                    return cached.flatMap(SecuritySymbol::getSymbol)
                            .map(symbol -> this.fetchQuote(isin, symbol))
                            .orElseGet(() -> this.done(Optional.empty()));
                }
                return this.withCall(() -> {
                    final Optional<SymbolMatch> match = this.provider.resolve(isin, this.apiKey);
                    PriceRefreshService.this.saveSymbol(this.provider.type(), isin,
                            match.map(SymbolMatch::symbol), this.now);
                    return match.map(found -> found.quote()
                                    .map(quote -> this.done(Optional.of(this.save(isin, quote))))
                                    .orElseGet(() -> this.fetchQuote(isin, found.symbol())))
                            .orElseGet(() -> this.done(Optional.empty()));
                });
            } catch (final PriceProviderException e) {
                LOG.warnf("Price refresh for user %d stopped at %s: %s", this.userId, isin, e.getMessage());
                this.error = Optional.of(e.getError());
                return false;
            }
        }

        private boolean fetchQuote(final String isin, final String symbol) {
            return this.withCall(() -> this.done(this.provider.latestQuote(symbol, this.apiKey)
                    .map(quote -> this.save(isin, quote))));
        }

        private Quote save(final String isin, final Quote quote) {
            PriceRefreshService.this.saveMarketPrice(this.userId, isin, quote, this.now);
            return quote;
        }

        /**
         * Runs a provider call if the budget allows it.
         */
        private boolean withCall(final BooleanSupplier call) {
            return Optional.of(this.calls)
                    .filter(calls -> calls < PriceRefreshService.this.maxCalls)
                    .map(calls -> {
                        this.calls = calls + 1;
                        return call.getAsBoolean();
                    })
                    .orElse(false);
        }

        /**
         * Counts a processed security.
         */
        private boolean done(final Optional<Quote> quote) {
            this.processed++;
            quote.ifPresentOrElse(found -> this.updated++, () -> this.notFound++);
            return true;
        }
    }
}
