package de.schwabe.finanzminister.forecast;

import de.schwabe.finanzminister.account.Account;
import de.schwabe.finanzminister.account.AccountRepository;
import de.schwabe.finanzminister.category.CategoryKind;
import de.schwabe.finanzminister.contract.Contract;
import de.schwabe.finanzminister.contract.ContractCandidate;
import de.schwabe.finanzminister.contract.ContractDetector;
import de.schwabe.finanzminister.contract.ContractRepository;
import de.schwabe.finanzminister.contract.Payment;
import de.schwabe.finanzminister.user.CurrentUser;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Collects the inputs of the balance forecast for the current user: today's balance of all accounts with a
 * balance set, active contracts, recurring income and the variable spending of the last full months.
 * Transfers between own accounts are ignored throughout.
 * <p>
 * Accounts excluded from net worth (for example loans) are outside the forecast: their balances and bookings are
 * ignored, and transfers from a forecast account to an excluded one (for example a loan instalment) count as
 * spending.
 */
@ApplicationScoped
public class ForecastService {

    /** Full months used to estimate variable spending. */
    static final int VARIABLE_MONTHS = 3;
    /** Months searched for recurring income. */
    static final int INCOME_MONTHS = 12;
    private static final BigDecimal DAYS_PER_MONTH = BigDecimal.valueOf(365)
            .divide(BigDecimal.valueOf(12), 10, RoundingMode.HALF_UP);

    private final AccountRepository accountRepository;
    private final ContractRepository contractRepository;
    private final CurrentUser currentUser;
    private final EntityManager entityManager;
    private final ContractDetector detector = new ContractDetector();
    private final ForecastCalculator calculator = new ForecastCalculator();

    public ForecastService(final AccountRepository accountRepository, final ContractRepository contractRepository,
            final CurrentUser currentUser, final EntityManager entityManager) {
        this.accountRepository = accountRepository;
        this.contractRepository = contractRepository;
        this.currentUser = currentUser;
        this.entityManager = entityManager;
    }

    /**
     * @param months number of month ends to forecast, starting with the current month
     */
    public Forecast forecast(final int months) {
        final LocalDate today = LocalDate.now();
        final LocalDate until = YearMonth.from(today).plusMonths(months - 1L).atEndOfMonth();
        final List<Account> accounts = this.accountRepository.listIncludedInNetWorth(this.currentUser.id());
        final List<BigDecimal> balances = accounts.stream()
                .map(account -> this.accountRepository.balanceAt(account, today))
                .flatMap(Optional::stream)
                .toList();
        if (balances.isEmpty()) {
            return this.calculator.unavailable(today, until);
        }
        final BigDecimal balance = balances.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        final List<RecurringItem> items = Stream.of(this.contracts(), this.recurringIncome(today))
                .flatMap(List::stream)
                .toList();
        return this.calculator.calculate(today, until, balance, items, this.variableMonthly(today));
    }

    private List<RecurringItem> contracts() {
        final Set<Long> excluded = this.contractsOfExcludedAccounts();
        return this.contractRepository.listSorted(this.currentUser.id()).stream()
                .filter(contract -> contract.isActive() && !contract.isIgnored())
                .filter(contract -> !excluded.contains(contract.getId()))
                .map(contract -> contract.getNextDue().map(nextDue -> this.toItem(contract, nextDue)))
                .flatMap(Optional::stream)
                .toList();
    }

    /**
     * Contracts whose payments were all booked on accounts excluded from net worth, such as loan interest.
     */
    private Set<Long> contractsOfExcludedAccounts() {
        return Set.copyOf(this.entityManager.createQuery("""
                        select b.contract.id from Booking b
                        where b.account.user.id = :userId and b.contract is not null
                        group by b.contract.id
                        having sum(case when b.account.excludedFromNetWorth = true then 0 else 1 end) = 0
                        """, Long.class)
                .setParameter("userId", this.currentUser.id())
                .getResultList());
    }

    private RecurringItem toItem(final Contract contract, final LocalDate nextDue) {
        return new RecurringItem(contract.getName(), ForecastEntryKind.CONTRACT,
                contract.getExpectedAmount().abs().negate(), contract.getBillingInterval(), nextDue);
    }

    /**
     * Detects recurring income with the contract detector, which only looks at debits: incoming payments are
     * passed in negated. Income counts as active under the same rule as contracts.
     */
    private List<RecurringItem> recurringIncome(final LocalDate today) {
        final List<Payment> incoming = this.entityManager.createQuery("""
                        select new de.schwabe.finanzminister.contract.Payment(b.id, coalesce(b.valueDate, b.bookingDate),
                            -b.amount, b.counterpartyName, b.counterpartyIban, b.purpose, b.creditorId,
                            b.mandateReference, c.id)
                        from Booking b left join b.category c
                        where b.account.user.id = :userId and b.amount > 0 and b.bookingDate >= :from
                            and b.account.excludedFromNetWorth = false and b.refundLink is null
                            and (c is null or c.kind <> :transfer or exists (
                                select a.id from Account a where a.user.id = b.account.user.id
                                    and a.excludedFromNetWorth = true and a.iban = b.counterpartyIban))
                        """, Payment.class)
                .setParameter("userId", this.currentUser.id())
                .setParameter("from", today.minusMonths(INCOME_MONTHS))
                .setParameter("transfer", CategoryKind.TRANSFER)
                .getResultList();
        return this.detector.detect(incoming).stream()
                .filter(candidate -> !candidate.lastSeen()
                        .plusDays(candidate.interval().typicalDays() * 3L / 2L)
                        .isBefore(today))
                .map(this::incomeItem)
                .toList();
    }

    private RecurringItem incomeItem(final ContractCandidate candidate) {
        return new RecurringItem(candidate.name(), ForecastEntryKind.INCOME, candidate.expectedAmount().abs(),
                candidate.interval(), candidate.interval().next(candidate.lastSeen()));
    }

    /**
     * Average monthly spending of the last full months that is not linked to a contract. If the bookings start
     * later, only the covered days count.
     */
    private BigDecimal variableMonthly(final LocalDate today) {
        final YearMonth current = YearMonth.from(today);
        final LocalDate windowStart = current.minusMonths(VARIABLE_MONTHS).atDay(1);
        final LocalDate windowEnd = current.minusMonths(1).atEndOfMonth();
        return this.firstBookingDate()
                .map(first -> first.isAfter(windowStart) ? first : windowStart)
                .filter(from -> !from.isAfter(windowEnd))
                .map(from -> this.variableSpending(from, windowEnd)
                        .multiply(DAYS_PER_MONTH)
                        .divide(BigDecimal.valueOf(ChronoUnit.DAYS.between(from, windowEnd) + 1), 2,
                                RoundingMode.HALF_UP))
                .orElse(BigDecimal.ZERO);
    }

    private Optional<LocalDate> firstBookingDate() {
        return Optional.ofNullable(this.entityManager
                .createQuery("select min(b.bookingDate) from Booking b where b.account.user.id = :userId "
                                + "and b.account.excludedFromNetWorth = false",
                        LocalDate.class)
                .setParameter("userId", this.currentUser.id())
                .getSingleResult());
    }

    private BigDecimal variableSpending(final LocalDate from, final LocalDate to) {
        return this.entityManager.createQuery("""
                        select coalesce(sum(b.amount - b.nettedAmount), 0) from Booking b left join b.category c
                        where b.account.user.id = :userId and b.amount < 0 and b.contract is null
                            and b.bookingDate between :from and :to and b.account.excludedFromNetWorth = false
                            and (c is null or c.kind <> :transfer or exists (
                                select a.id from Account a where a.user.id = b.account.user.id
                                    and a.excludedFromNetWorth = true and a.iban = b.counterpartyIban))
                        """, BigDecimal.class)
                .setParameter("userId", this.currentUser.id())
                .setParameter("from", from)
                .setParameter("to", to)
                .setParameter("transfer", CategoryKind.TRANSFER)
                .getSingleResult()
                .negate();
    }
}
