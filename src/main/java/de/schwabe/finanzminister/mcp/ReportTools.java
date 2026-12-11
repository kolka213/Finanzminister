package de.schwabe.finanzminister.mcp;

import de.schwabe.finanzminister.budget.BudgetOverview;
import de.schwabe.finanzminister.budget.BudgetService;
import de.schwabe.finanzminister.contract.ContractOverview;
import de.schwabe.finanzminister.contract.ContractService;
import de.schwabe.finanzminister.dashboard.Dashboard;
import de.schwabe.finanzminister.dashboard.DashboardService;
import de.schwabe.finanzminister.forecast.Forecast;
import de.schwabe.finanzminister.forecast.ForecastService;
import de.schwabe.finanzminister.portfolio.NetWorthPoint;
import de.schwabe.finanzminister.portfolio.Portfolio;
import de.schwabe.finanzminister.portfolio.PortfolioService;
import de.schwabe.finanzminister.savings.SavingsGoalDto;
import de.schwabe.finanzminister.savings.SavingsGoalService;
import io.quarkiverse.mcp.server.Tool;
import io.quarkiverse.mcp.server.ToolArg;
import java.time.YearMonth;
import java.util.List;

/**
 * Read-only MCP tools that return the same figures as the app's pages: dashboard, budgets, contracts, savings
 * goals, forecast, portfolio and net worth.
 */
@McpToolErrors
public class ReportTools {

    /** Same upper bound as the forecast page. */
    static final int MAX_FORECAST_MONTHS = 12;

    private static final String MONTH = "Month as YYYY-MM, e.g. 2026-11.";
    private static final String NETTED = " Amounts are net of linked refunds; transfers between own accounts are "
            + "not counted as income or expense.";

    private final DashboardService dashboardService;
    private final BudgetService budgetService;
    private final ContractService contractService;
    private final SavingsGoalService savingsGoalService;
    private final ForecastService forecastService;
    private final PortfolioService portfolioService;

    public ReportTools(final DashboardService dashboardService, final BudgetService budgetService,
            final ContractService contractService, final SavingsGoalService savingsGoalService,
            final ForecastService forecastService, final PortfolioService portfolioService) {
        this.dashboardService = dashboardService;
        this.budgetService = budgetService;
        this.contractService = contractService;
        this.savingsGoalService = savingsGoalService;
        this.forecastService = forecastService;
        this.portfolioService = portfolioService;
    }

    @Tool(description = "Cash flow for a month range, as on the dashboard: income, expenses and savings rate per "
            + "month, expenses per category and the balance curve." + NETTED, structuredContent = true,
            annotations = @Tool.Annotations(readOnlyHint = true))
    public Dashboard getCashflow(@ToolArg(description = "First month. " + MONTH) final String fromMonth,
            @ToolArg(description = "Last month (inclusive). " + MONTH) final String toMonth) {
        final YearMonth[] range = McpArguments.monthRange(fromMonth, toMonth);
        return this.dashboardService.build(range[0], range[1]);
    }

    @Tool(description = "Budgets of one month: limit, spent amount and remainder per category." + NETTED,
            structuredContent = true, annotations = @Tool.Annotations(readOnlyHint = true))
    public BudgetOverview getBudgets(@ToolArg(description = MONTH) final String month) {
        return this.budgetService.overview(McpArguments.month(month));
    }

    @Tool(description = "Detected contracts and subscriptions (recurring payments) with interval, amount, next "
            + "due date and the monthly and yearly totals.", structuredContent = true,
            annotations = @Tool.Annotations(readOnlyHint = true))
    public ContractOverview getContracts() {
        return this.contractService.overview();
    }

    @Tool(description = "Savings goals with target amount, saved amount, target date and progress.",
            structuredContent = true, annotations = @Tool.Annotations(readOnlyHint = true))
    public SavingsGoals getSavingsGoals() {
        return new SavingsGoals(this.savingsGoalService.list());
    }

    @Tool(description = "Balance forecast for the next months, projected from today's balances, active contracts, "
            + "recurring income and recent variable spending (transfers ignored).", structuredContent = true,
            annotations = @Tool.Annotations(readOnlyHint = true))
    public Forecast getForecast(@ToolArg(description = "Number of months to project, 1 to 12.",
            defaultValue = "6") final int months) {
        return this.forecastService.forecast(Math.clamp(months, 1, MAX_FORECAST_MONTHS));
    }

    @Tool(description = "Securities portfolio: holdings (ISIN, name, quantity, invested amount, price, value, "
            + "gain) and totals. Prices are the newest of the last trade price, a fetched market price and a "
            + "price entered by the user.", structuredContent = true,
            annotations = @Tool.Annotations(readOnlyHint = true))
    public Portfolio getPortfolio() {
        return this.portfolioService.portfolio();
    }

    @Tool(description = "Net worth per month-end: account balances plus portfolio value. Only accounts with a "
            + "balance entered by the user are included.", structuredContent = true,
            annotations = @Tool.Annotations(readOnlyHint = true))
    public NetWorth getNetWorth(@ToolArg(description = "First month. " + MONTH) final String fromMonth,
            @ToolArg(description = "Last month (inclusive). " + MONTH) final String toMonth) {
        final YearMonth[] range = McpArguments.monthRange(fromMonth, toMonth);
        return new NetWorth(this.portfolioService.netWorth(range[0], range[1]));
    }

    /**
     * Structured tool results must be JSON objects, so lists are wrapped.
     */
    public record SavingsGoals(List<SavingsGoalDto> savingsGoals) {
    }

    public record NetWorth(List<NetWorthPoint> points) {
    }
}
