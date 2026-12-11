package de.schwabe.finanzminister.budget;

import de.schwabe.finanzminister.category.Category;
import de.schwabe.finanzminister.category.CategoryKind;
import de.schwabe.finanzminister.category.CategoryRepository;
import de.schwabe.finanzminister.common.BadRequestMessageException;
import de.schwabe.finanzminister.common.ErrorCode;
import de.schwabe.finanzminister.common.ResourceNotFoundException;
import de.schwabe.finanzminister.user.CurrentUser;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.Tuple;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@ApplicationScoped
public class BudgetService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final BudgetRepository budgetRepository;
    private final CategoryRepository categoryRepository;
    private final CurrentUser currentUser;

    public BudgetService(final BudgetRepository budgetRepository, final CategoryRepository categoryRepository,
            final CurrentUser currentUser) {
        this.budgetRepository = budgetRepository;
        this.categoryRepository = categoryRepository;
        this.currentUser = currentUser;
    }

    public BudgetOverview overview(final YearMonth month) {
        final Map<Long, BigDecimal> spentByCategory = this.spentByCategory(month);
        final List<BudgetDto> budgets = this.budgetRepository.listWithCategory(this.currentUser.id()).stream()
                .map(budget -> this.toDto(budget,
                        spentByCategory.getOrDefault(budget.getCategory().getId(), BigDecimal.ZERO)))
                .toList();
        return new BudgetOverview(month.toString(), budgets,
                budgets.stream().map(BudgetDto::monthlyLimit).reduce(BigDecimal.ZERO, BigDecimal::add),
                budgets.stream().map(BudgetDto::spent).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    @Transactional
    public Budget save(final SaveBudgetRequest request) {
        final Category category = this.categoryRepository.findByIdOptional(request.categoryId())
                .filter(candidate -> candidate.getKind() == CategoryKind.EXPENSE)
                .orElseThrow(() -> new BadRequestMessageException(ErrorCode.BUDGET_EXPENSE_CATEGORY_ONLY));
        final Budget budget = this.budgetRepository.findByCategory(this.currentUser.id(), category.getId())
                .orElseGet(() -> new Budget(this.currentUser.reference(), category, request.monthlyLimit()));
        budget.setMonthlyLimit(request.monthlyLimit());
        this.budgetRepository.persist(budget);
        return budget;
    }

    @Transactional
    public void delete(final long id) {
        final Budget budget = this.budgetRepository.findByIdAndUser(id, this.currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.BUDGET_NOT_FOUND));
        this.budgetRepository.delete(budget);
    }

    private BudgetDto toDto(final Budget budget, final BigDecimal spent) {
        final BigDecimal limit = budget.getMonthlyLimit();
        final int percent = spent.multiply(HUNDRED).divide(limit, 0, RoundingMode.HALF_UP).intValue();
        return new BudgetDto(budget.getId(), budget.getCategory().getId(), budget.getCategory().getName(),
                budget.getCategory().getCode().orElse(null), budget.getCategory().getColor(), limit, spent,
                limit.subtract(spent), percent);
    }

    /**
     * Net spending per category in the month, at least 0. Expenses refunded through a refund link only count
     * with their remainder.
     */
    private Map<Long, BigDecimal> spentByCategory(final YearMonth month) {
        return this.budgetRepository.getEntityManager()
                .createQuery("select b.category.id, sum(b.amount - b.nettedAmount) from Booking b "
                        + "where b.category is not null "
                        + "and b.account.user.id = :userId and b.bookingDate between :from and :to "
                        + "group by b.category.id", Tuple.class)
                .setParameter("userId", this.currentUser.id())
                .setParameter("from", month.atDay(1))
                .setParameter("to", month.atEndOfMonth())
                .getResultList().stream()
                .collect(Collectors.toMap(row -> row.get(0, Long.class),
                        row -> row.get(1, BigDecimal.class).negate().max(BigDecimal.ZERO)));
    }
}
