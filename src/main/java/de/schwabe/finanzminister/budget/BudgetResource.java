package de.schwabe.finanzminister.budget;

import jakarta.validation.Valid;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import java.time.YearMonth;
import java.util.Optional;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/budgets")
@Tag(name = "Budgets")
public class BudgetResource {

    private final BudgetService budgetService;

    public BudgetResource(final BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    /**
     * @param month month in the format {@code 2026-11}, defaults to the current month
     */
    @GET
    public BudgetOverview getBudgetOverview(@QueryParam("month") final String month) {
        return this.budgetService.overview(Optional.ofNullable(month).map(YearMonth::parse).orElseGet(YearMonth::now));
    }

    @POST
    public SavedBudget saveBudget(@Valid final SaveBudgetRequest request) {
        final Budget budget = this.budgetService.save(request);
        return new SavedBudget(budget.getId());
    }

    @DELETE
    @Path("/{id}")
    public void deleteBudget(@PathParam("id") final long id) {
        this.budgetService.delete(id);
    }

    public record SavedBudget(Long id) {
    }
}
