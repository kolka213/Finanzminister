package de.schwabe.finanzminister.portfolio.price;

import de.schwabe.finanzminister.user.CurrentUser;
import jakarta.validation.Valid;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * The user's market data provider (bring your own API key) and fetching prices from it.
 */
@Path("/portfolio")
@Tag(name = "Portfolio")
public class PriceProviderResource {

    private final PriceProviderService priceProviderService;
    private final PriceRefreshService priceRefreshService;
    private final CurrentUser currentUser;

    public PriceProviderResource(final PriceProviderService priceProviderService,
            final PriceRefreshService priceRefreshService, final CurrentUser currentUser) {
        this.priceProviderService = priceProviderService;
        this.priceRefreshService = priceRefreshService;
        this.currentUser = currentUser;
    }

    @GET
    @Path("/price-provider")
    public PriceProviderStatus getPriceProvider() {
        return this.priceProviderService.status();
    }

    @PUT
    @Path("/price-provider")
    public PriceProviderStatus savePriceProvider(@Valid final SavePriceProviderRequest request) {
        return this.priceProviderService.save(request);
    }

    @DELETE
    @Path("/price-provider")
    public void deletePriceProvider() {
        this.priceProviderService.delete();
    }

    /**
     * Fetches current prices now instead of waiting for the daily refresh. Uses calls of the user's API limit.
     */
    @POST
    @Path("/prices/refresh")
    public PriceRefreshResult refreshPrices() {
        return this.priceRefreshService.refresh(this.currentUser.id());
    }
}
