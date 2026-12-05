package de.schwabe.finanzminister.portfolio;

import de.schwabe.finanzminister.account.Account;
import de.schwabe.finanzminister.account.AccountBalanceCalculator;
import de.schwabe.finanzminister.account.AccountRepository;
import de.schwabe.finanzminister.booking.BookingStatus;
import de.schwabe.finanzminister.user.CurrentUser;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.Tuple;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Portfolio holdings calculated from the securities trades in the bookings, valuated with the latest known price
 * (the user's own price or the execution price of the latest trade, whichever is newer), and the net worth
 * (account balances plus portfolio value) over time.
 */
@ApplicationScoped
public class PortfolioService {

    private static final int MONEY_SCALE = 2;

    private final AccountRepository accountRepository;
    private final AccountBalanceCalculator balanceCalculator;
    private final SecurityPriceRepository priceRepository;
    private final CurrentUser currentUser;

    public PortfolioService(final AccountRepository accountRepository,
            final AccountBalanceCalculator balanceCalculator, final SecurityPriceRepository priceRepository,
            final CurrentUser currentUser) {
        this.accountRepository = accountRepository;
        this.balanceCalculator = balanceCalculator;
        this.priceRepository = priceRepository;
        this.currentUser = currentUser;
    }

    public Portfolio portfolio() {
        final Map<String, List<SecurityTrade>> trades = this.tradesByIsin();
        final Map<String, List<SecurityPrice>> prices = this.pricesByIsin();
        final LocalDate today = LocalDate.now();
        final List<Holding> holdings = trades.entrySet().stream()
                .map(entry -> this.holding(entry.getKey(), entry.getValue(),
                        prices.getOrDefault(entry.getKey(), List.of()), today))
                .flatMap(Optional::stream)
                .sorted(Comparator.comparing(Holding::value).reversed())
                .toList();
        final BigDecimal value = holdings.stream().map(Holding::value).reduce(BigDecimal.ZERO, BigDecimal::add);
        final BigDecimal netInvested = holdings.stream().map(Holding::netInvested)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Portfolio(holdings, value, netInvested, value.subtract(netInvested));
    }

    /**
     * Stores the user's price of a security for a day, replacing an earlier price of the same day.
     */
    @Transactional
    public void savePrice(final String isin, final SavePriceRequest request) {
        final long userId = this.currentUser.id();
        final LocalDate date = Optional.ofNullable(request.date()).orElseGet(LocalDate::now);
        this.priceRepository.findByDate(userId, isin, date)
                .ifPresentOrElse(price -> price.setPrice(request.price()),
                        () -> this.priceRepository.persist(
                                new SecurityPrice(this.currentUser.reference(), isin, date, request.price())));
    }

    /**
     * Net worth at each month end from {@code fromMonth} to {@code toMonth}; the current month ends today.
     */
    public List<NetWorthPoint> netWorth(final YearMonth fromMonth, final YearMonth toMonth) {
        final List<Account> accounts = this.accountRepository.listByUser(this.currentUser.id()).stream()
                .filter(account -> account.getBalance().isPresent() && account.getBalanceDate().isPresent())
                .toList();
        final Map<String, List<SecurityTrade>> trades = this.tradesByIsin();
        final Map<String, List<SecurityPrice>> prices = this.pricesByIsin();
        final LocalDate today = LocalDate.now();
        return Stream.iterate(fromMonth, month -> !month.isAfter(toMonth), month -> month.plusMonths(1))
                .map(month -> month.atEndOfMonth().isAfter(today) ? today : month.atEndOfMonth())
                .filter(date -> !date.isBefore(fromMonth.atDay(1)))
                .distinct()
                .map(date -> {
                    final BigDecimal cash = accounts.stream()
                            .map(account -> this.balanceCalculator.balanceAt(account, date))
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    final BigDecimal securities = trades.entrySet().stream()
                            .map(entry -> this.holding(entry.getKey(), entry.getValue(),
                                    prices.getOrDefault(entry.getKey(), List.of()), date))
                            .flatMap(Optional::stream)
                            .map(Holding::value)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new NetWorthPoint(date, cash, securities, cash.add(securities));
                })
                .toList();
    }

    /**
     * The position in one security on a day; empty if nothing was held then (no trades yet or sold out).
     */
    private Optional<Holding> holding(final String isin, final List<SecurityTrade> allTrades,
            final List<SecurityPrice> allPrices, final LocalDate date) {
        final List<SecurityTrade> trades = allTrades.stream().filter(trade -> !trade.date().isAfter(date)).toList();
        final BigDecimal quantity = trades.stream().map(SecurityTrade::quantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return Optional.of(quantity)
                .filter(held -> held.signum() > 0)
                .flatMap(held -> this.latestPrice(trades, allPrices, date)
                        .map(price -> {
                            final BigDecimal netInvested = trades.stream().map(SecurityTrade::amount)
                                    .reduce(BigDecimal.ZERO, BigDecimal::add).negate();
                            final BigDecimal value = held.multiply(price.price())
                                    .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
                            return new Holding(isin, trades.getLast().name(), held, netInvested, price.price(),
                                    price.date(), price.source(), value, value.subtract(netInvested));
                        }));
    }

    /**
     * The newest price on or before the day; on the same day the user's price wins over the execution price.
     */
    private Optional<PricePoint> latestPrice(final List<SecurityTrade> trades, final List<SecurityPrice> prices,
            final LocalDate date) {
        final Stream<PricePoint> tradePrices = trades.stream()
                .flatMap(trade -> trade.unitPriceOptional().stream()
                        .map(price -> new PricePoint(trade.date(), price, PriceSource.TRADE)));
        final Stream<PricePoint> manualPrices = prices.stream()
                .filter(price -> !price.getPriceDate().isAfter(date))
                .map(price -> new PricePoint(price.getPriceDate(), price.getPrice(), PriceSource.MANUAL));
        return Stream.concat(tradePrices, manualPrices)
                .max(Comparator.comparing(PricePoint::date).thenComparing(PricePoint::source));
    }

    private Map<String, List<SecurityTrade>> tradesByIsin() {
        return this.accountRepository.getEntityManager().createQuery("""
                        select b.securityIsin, b.securityName, b.bookingDate, b.securityQuantity, b.amount,
                            b.securityUnitPrice
                        from Booking b
                        where b.account.user.id = :userId and b.status = :booked and b.securityIsin is not null
                        order by b.bookingDate, b.id
                        """, Tuple.class)
                .setParameter("userId", this.currentUser.id())
                .setParameter("booked", BookingStatus.BOOKED)
                .getResultList().stream()
                .map(row -> new SecurityTrade(row.get(0, String.class), row.get(1, String.class),
                        row.get(2, LocalDate.class), row.get(3, BigDecimal.class), row.get(4, BigDecimal.class),
                        row.get(5, BigDecimal.class)))
                .collect(Collectors.groupingBy(SecurityTrade::isin));
    }

    private Map<String, List<SecurityPrice>> pricesByIsin() {
        return this.priceRepository.listByUser(this.currentUser.id()).stream()
                .collect(Collectors.groupingBy(SecurityPrice::getIsin));
    }

    private record PricePoint(LocalDate date, BigDecimal price, PriceSource source) {
    }
}
