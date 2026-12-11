package de.schwabe.finanzminister.portfolio.price;

/**
 * A provider call failed. The message never contains the API key.
 */
public class PriceProviderException extends RuntimeException {

    private final PriceRefreshError error;

    public PriceProviderException(final PriceRefreshError error, final String message) {
        super(message);
        this.error = error;
    }

    public PriceRefreshError getError() {
        return this.error;
    }
}
