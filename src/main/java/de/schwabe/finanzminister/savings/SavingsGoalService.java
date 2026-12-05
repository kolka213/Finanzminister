package de.schwabe.finanzminister.savings;

import de.schwabe.finanzminister.account.Account;
import de.schwabe.finanzminister.account.AccountRepository;
import de.schwabe.finanzminister.booking.BookingStatus;
import de.schwabe.finanzminister.common.ErrorCode;
import de.schwabe.finanzminister.common.ResourceNotFoundException;
import de.schwabe.finanzminister.user.CurrentUser;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class SavingsGoalService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final SavingsGoalRepository savingsGoalRepository;
    private final AccountRepository accountRepository;
    private final CurrentUser currentUser;

    public SavingsGoalService(final SavingsGoalRepository savingsGoalRepository,
            final AccountRepository accountRepository, final CurrentUser currentUser) {
        this.savingsGoalRepository = savingsGoalRepository;
        this.accountRepository = accountRepository;
        this.currentUser = currentUser;
    }

    public List<SavingsGoalDto> list() {
        final LocalDate today = LocalDate.now();
        return this.savingsGoalRepository.listByUser(this.currentUser.id()).stream()
                .map(goal -> this.toDto(goal, today))
                .toList();
    }

    @Transactional
    public SavingsGoalDto create(final SaveSavingsGoalRequest request) {
        final SavingsGoal goal = new SavingsGoal(this.currentUser.reference());
        this.apply(goal, request);
        this.savingsGoalRepository.persist(goal);
        return this.toDto(goal, LocalDate.now());
    }

    @Transactional
    public SavingsGoalDto update(final long id, final SaveSavingsGoalRequest request) {
        final SavingsGoal goal = this.find(id);
        this.apply(goal, request);
        return this.toDto(goal, LocalDate.now());
    }

    @Transactional
    public void delete(final long id) {
        this.savingsGoalRepository.delete(this.find(id));
    }

    private SavingsGoal find(final long id) {
        return this.savingsGoalRepository.findByIdAndUser(id, this.currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.SAVINGS_GOAL_NOT_FOUND));
    }

    private void apply(final SavingsGoal goal, final SaveSavingsGoalRequest request) {
        final Optional<Account> account = request.optionalAccountId()
                .map(accountId -> this.accountRepository.findByIdAndUser(accountId, this.currentUser.id())
                        .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.ACCOUNT_NOT_FOUND)));
        goal.update(request.name().strip(), request.targetAmount(), request.optionalTargetDate(), account,
                request.savedAmountOrZero());
    }

    SavingsGoalDto toDto(final SavingsGoal goal, final LocalDate today) {
        final BigDecimal target = goal.getTargetAmount();
        final BigDecimal current = goal.getAccount()
                .map(account -> this.balanceAt(account, today))
                .orElse(goal.getSavedAmount());
        final BigDecimal remaining = target.subtract(current).max(BigDecimal.ZERO);
        final boolean reached = remaining.signum() == 0;
        final int percent = current.max(BigDecimal.ZERO).multiply(HUNDRED)
                .divide(target, 0, RoundingMode.DOWN).min(HUNDRED).intValue();
        final boolean overdue = !reached && goal.getTargetDate().filter(date -> date.isBefore(today)).isPresent();
        final BigDecimal monthlyRate = goal.getTargetDate()
                .filter(date -> !reached && !overdue)
                .map(date -> ChronoUnit.MONTHS.between(YearMonth.from(today), YearMonth.from(date)) + 1)
                .map(months -> remaining.divide(BigDecimal.valueOf(months), 2, RoundingMode.UP))
                .orElse(null);
        return new SavingsGoalDto(goal.getId(), goal.getName(), target, goal.getTargetDate().orElse(null),
                goal.getAccount().map(Account::getId).orElse(null),
                goal.getAccount().map(Account::getName).orElse(null), goal.getSavedAmount(), current, remaining,
                percent, monthlyRate, reached, overdue);
    }

    /**
     * Balance of the account on the given date, calculated from its reference balance and the booked transactions
     * in between. Without a reference balance the account counts as 0.
     */
    private BigDecimal balanceAt(final Account account, final LocalDate date) {
        return account.getBalance()
                .flatMap(reference -> account.getBalanceDate().map(referenceDate -> {
                    final boolean forward = date.isAfter(referenceDate);
                    final BigDecimal between = this.accountRepository.getEntityManager().createQuery("""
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
                }))
                .orElse(BigDecimal.ZERO);
    }
}
