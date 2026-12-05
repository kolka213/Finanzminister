package de.schwabe.finanzminister.portfolio;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Response;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

@Path("/portfolio")
public class PortfolioResource {

    private static final int DEFAULT_MONTHS = 12;

    private final PortfolioService portfolioService;

    public PortfolioResource(final PortfolioService portfolioService) {
        this.portfolioService = portfolioService;
    }

    @GET
    public Portfolio portfolio() {
        return this.portfolioService.portfolio();
    }

    @PUT
    @Path("/prices/{isin}")
    public Response savePrice(@PathParam("isin") @Pattern(regexp = "[A-Z]{2}[A-Z0-9]{9}[0-9]") final String isin,
            @Valid final SavePriceRequest request) {
        this.portfolioService.savePrice(isin, request);
        return Response.noContent().build();
    }

    /**
     * @param from first month, e.g. {@code 2026-01}; defaults to the last twelve months
     * @param to   last month; defaults to the current month
     */
    @GET
    @Path("/net-worth")
    public List<NetWorthPoint> netWorth(@QueryParam("from") final String from, @QueryParam("to") final String to) {
        final YearMonth toMonth = Optional.ofNullable(to).map(YearMonth::parse).orElseGet(YearMonth::now);
        final YearMonth fromMonth = Optional.ofNullable(from).map(YearMonth::parse)
                .orElseGet(() -> toMonth.minusMonths(DEFAULT_MONTHS - 1L));
        return this.portfolioService.netWorth(fromMonth.isAfter(toMonth) ? toMonth : fromMonth, toMonth);
    }
}
