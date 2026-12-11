package de.schwabe.finanzminister.portfolio.price;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jetbrains.annotations.Nullable;

/**
 * @param apiKey the user's API key at the provider; empty keeps the stored key
 */
public record SavePriceProviderRequest(@NotNull PriceProviderType provider,
        @Nullable @Size(max = 200) String apiKey) {
}
