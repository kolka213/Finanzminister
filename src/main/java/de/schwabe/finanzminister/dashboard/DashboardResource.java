package de.schwabe.finanzminister.dashboard;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import java.time.YearMonth;
import java.util.Optional;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/dashboard")
@Tag(name = "Dashboard")
public class DashboardResource {

    private static final int DEFAULT_MONTHS = 12;

    private final DashboardService dashboardService;

    public DashboardResource(final DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /**
     * @param from first month, e.g. {@code 2026-01}; defaults to the last twelve months
     * @param to   last month; defaults to the current month
     */
    @GET
    public Dashboard getDashboard(@QueryParam("from") final String from, @QueryParam("to") final String to) {
        final YearMonth toMonth = Optional.ofNullable(to).map(YearMonth::parse).orElseGet(YearMonth::now);
        final YearMonth fromMonth = Optional.ofNullable(from).map(YearMonth::parse)
                .orElseGet(() -> toMonth.minusMonths(DEFAULT_MONTHS - 1L));
        return this.dashboardService.build(fromMonth.isAfter(toMonth) ? toMonth : fromMonth, toMonth);
    }
}
