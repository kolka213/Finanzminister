package de.schwabe.finanzminister.dashboard;

import de.schwabe.finanzminister.account.Account;
import de.schwabe.finanzminister.account.AccountRepository;
import de.schwabe.finanzminister.booking.BookingStatus;
import de.schwabe.finanzminister.category.CategoryKind;
import de.schwabe.finanzminister.contract.ContractService;
import de.schwabe.finanzminister.user.CurrentUser;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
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
 * Key figures for the dashboard. Transfers between own accounts and securities transactions
 * do not count as income or expenses.
 */
@ApplicationScoped
public class DashboardService {

    private static final String NOT_TRANSFER = "(c is null or c.kind <> :transfer)";
    private static final String UNCATEGORIZED = "Uncategorized";
    private static final String UNCATEGORIZED_COLOR = "#BDBDBD";

    private final AccountRepository accountRepository;
    private final ContractService contractService;
    private final CurrentUser currentUser;

    public DashboardService(final AccountRepository accountRepository, final ContractService contractService,
            final CurrentUser currentUser) {
        this.accountRepository = accountRepository;
        this.contractService = contractService;
        this.currentUser = currentUser;
    }

    public Dashboard build(final YearMonth fromMonth, final YearMonth toMonth) {
        final LocalDate from = fromMonth.atDay(1);
        final LocalDate to = toMonth.atEndOfMonth();
        final List<MonthlyCashflow> months = this.monthlyCashflow(fromMonth, toMonth);
        final BigDecimal income = months.stream().map(MonthlyCashflow::income).reduce(BigDecimal.ZERO, BigDecimal::add);
        final BigDecimal expenses = months.stream().map(MonthlyCashflow::expenses)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        final Integer savingsRate = Optional.of(income)
                .filter(value -> value.signum() > 0)
                .map(value -> value.subtract(expenses).multiply(BigDecimal.valueOf(100))
                        .divide(value, 0, RoundingMode.HALF_UP).intValue())
                .orElse(null);
        return new Dashboard(from, to, income, expenses, savingsRate,
                this.contractService.overview().monthlyFixedCosts(), this.uncategorizedCount(from, to), months,
                this.categorySpending(from, to), this.balances(fromMonth, toMonth));
    }

    private List<MonthlyCashflow> monthlyCashflow(final YearMonth fromMonth, final YearMonth toMonth) {
        final Map<YearMonth, Tuple> rows = this.em().createQuery("""
                        select year(b.bookingDate), month(b.bookingDate),
                            coalesce(sum(case when b.amount > 0 then b.amount else 0 end), 0),
                            coalesce(sum(case when b.amount < 0 then b.amount else 0 end), 0)
                        from Booking b left join b.category c
                        where b.account.user.id = :userId and b.bookingDate between :from and :to and\s"""
                        + NOT_TRANSFER + """
                        group by year(b.bookingDate), month(b.bookingDate)
                        """, Tuple.class)
                .setParameter("userId", this.currentUser.id())
                .setParameter("from", fromMonth.atDay(1))
                .setParameter("to", toMonth.atEndOfMonth())
                .setParameter("transfer", CategoryKind.TRANSFER)
                .getResultList().stream()
                .collect(Collectors.toMap(row -> YearMonth.of(row.get(0, Integer.class), row.get(1, Integer.class)),
                        row -> row));
        return Stream.iterate(fromMonth, month -> !month.isAfter(toMonth), month -> month.plusMonths(1))
                .map(month -> Optional.ofNullable(rows.get(month))
                        .map(row -> this.cashflow(month, row.get(2, BigDecimal.class),
                                row.get(3, BigDecimal.class).negate()))
                        .orElseGet(() -> this.cashflow(month, BigDecimal.ZERO, BigDecimal.ZERO)))
                .toList();
    }

    private MonthlyCashflow cashflow(final YearMonth month, final BigDecimal income, final BigDecimal expenses) {
        return new MonthlyCashflow(month.toString(), income, expenses, income.subtract(expenses));
    }

    private List<CategorySpending> categorySpending(final LocalDate from, final LocalDate to) {
        return this.em().createQuery("""
                        select c.id, c.name, c.code, c.color, sum(b.amount)
                        from Booking b left join b.category c
                        where b.account.user.id = :userId and b.bookingDate between :from and :to
                            and (c is null or c.kind = :expense)
                        group by c.id, c.name, c.code, c.color
                        """, Tuple.class)
                .setParameter("userId", this.currentUser.id())
                .setParameter("from", from)
                .setParameter("to", to)
                .setParameter("expense", CategoryKind.EXPENSE)
                .getResultList().stream()
                .map(row -> new CategorySpending(row.get(0, Long.class),
                        Optional.ofNullable(row.get(1, String.class)).orElse(UNCATEGORIZED),
                        row.get(2, String.class),
                        Optional.ofNullable(row.get(3, String.class)).orElse(UNCATEGORIZED_COLOR),
                        row.get(4, BigDecimal.class).negate()))
                .filter(spending -> spending.amount().signum() > 0)
                .sorted(Comparator.comparing(CategorySpending::amount).reversed())
                .toList();
    }

    private long uncategorizedCount(final LocalDate from, final LocalDate to) {
        return this.em().createQuery(
                        "select count(b) from Booking b where b.account.user.id = :userId and b.category is null "
                                + "and b.bookingDate between :from and :to",
                        Long.class)
                .setParameter("userId", this.currentUser.id())
                .setParameter("from", from)
                .setParameter("to", to)
                .getSingleResult();
    }

    /**
     * Calculates the balance at each month end backwards or forwards from the reference date using the booked transactions.
     */
    private List<BalancePoint> balances(final YearMonth fromMonth, final YearMonth toMonth) {
        final List<Account> accounts = this.accountRepository.listByUser(this.currentUser.id()).stream()
                .filter(account -> account.getBalance().isPresent() && account.getBalanceDate().isPresent())
                .toList();
        if (accounts.isEmpty()) {
            return List.of();
        }
        final LocalDate today = LocalDate.now();
        return Stream.iterate(fromMonth, month -> !month.isAfter(toMonth), month -> month.plusMonths(1))
                .map(month -> month.atEndOfMonth().isAfter(today) ? today : month.atEndOfMonth())
                .filter(date -> !date.isBefore(fromMonth.atDay(1)))
                .distinct()
                .map(date -> new BalancePoint(date, accounts.stream()
                        .map(account -> this.balanceAt(account, date))
                        .reduce(BigDecimal.ZERO, BigDecimal::add)))
                .toList();
    }

    private BigDecimal balanceAt(final Account account, final LocalDate date) {
        final BigDecimal reference = account.getBalance().orElseThrow();
        final LocalDate referenceDate = account.getBalanceDate().orElseThrow();
        final boolean forward = date.isAfter(referenceDate);
        final BigDecimal between = this.em().createQuery("""
                        select coalesce(sum(b.amount), 0) from Booking b
                        where b.account.id = :account and b.status = :booked
                            and b.bookingDate > :start and b.bookingDate <= :end
                        """, BigDecimal.class)
                .setParameter("account", account.getId())
                .setParameter("booked", BookingStatus.BOOKED)
                .setParameter("start", forward ? referenceDate : date)
                .setParameter("end", forward ? date : referenceDate)
                .getSingleResult();
        return forward ? reference.add(between) : reference.subtract(between);
    }

    private EntityManager em() {
        return this.accountRepository.getEntityManager();
    }
}
