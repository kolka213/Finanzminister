package de.finanzminister.dashboard;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import java.time.YearMonth;
import java.util.Optional;

@Path("/dashboard")
public class DashboardResource {

    private static final int DEFAULT_MONTHS = 12;

    private final DashboardService dashboardService;

    public DashboardResource(final DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /**
     * @param from erster Monat, z. B. {@code 2026-01}; Standard sind die letzten zwölf Monate
     * @param to   letzter Monat; Standard ist der aktuelle Monat
     */
    @GET
    public Dashboard dashboard(@QueryParam("from") final String from, @QueryParam("to") final String to) {
        final YearMonth toMonth = Optional.ofNullable(to).map(YearMonth::parse).orElseGet(YearMonth::now);
        final YearMonth fromMonth = Optional.ofNullable(from).map(YearMonth::parse)
                .orElseGet(() -> toMonth.minusMonths(DEFAULT_MONTHS - 1L));
        return this.dashboardService.build(fromMonth.isAfter(toMonth) ? toMonth : fromMonth, toMonth);
    }
}
