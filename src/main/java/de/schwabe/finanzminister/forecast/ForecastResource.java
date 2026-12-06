package de.schwabe.finanzminister.forecast;

import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/forecast")
@Tag(name = "Forecast")
public class ForecastResource {

    static final int MAX_MONTHS = 12;

    private final ForecastService forecastService;

    public ForecastResource(final ForecastService forecastService) {
        this.forecastService = forecastService;
    }

    /**
     * @param months number of month ends to forecast including the current month, 1 to 12; defaults to 3
     */
    @GET
    public Forecast getForecast(@QueryParam("months") @DefaultValue("3") final int months) {
        return this.forecastService.forecast(Math.max(1, Math.min(MAX_MONTHS, months)));
    }
}
