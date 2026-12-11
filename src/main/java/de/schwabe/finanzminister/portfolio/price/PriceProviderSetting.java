package de.schwabe.finanzminister.portfolio.price;

import de.schwabe.finanzminister.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * The market data provider a user fetches prices from, with their own API key. The key is never returned by the
 * API and never logged.
 */
@Entity
@Table(name = "price_provider_setting")
public class PriceProviderSetting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PriceProviderType provider;

    @Column(name = "api_key", nullable = false, length = 200)
    private String apiKey;

    @Column(name = "last_refresh_at")
    private OffsetDateTime lastRefreshAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "last_error", length = 30)
    private PriceRefreshError lastError;

    protected PriceProviderSetting() {
    }

    public PriceProviderSetting(final User user, final PriceProviderType provider, final String apiKey) {
        this.user = user;
        this.provider = provider;
        this.apiKey = apiKey;
    }

    public Long getId() {
        return this.id;
    }

    public User getUser() {
        return this.user;
    }

    public PriceProviderType getProvider() {
        return this.provider;
    }

    public void setProvider(final PriceProviderType provider) {
        this.provider = provider;
    }

    public String getApiKey() {
        return this.apiKey;
    }

    /**
     * Changes the key; the result of the last refresh no longer applies.
     */
    public void setApiKey(final String apiKey) {
        this.apiKey = apiKey;
        this.lastError = null;
    }

    public Optional<OffsetDateTime> getLastRefreshAt() {
        return Optional.ofNullable(this.lastRefreshAt);
    }

    public Optional<PriceRefreshError> getLastError() {
        return Optional.ofNullable(this.lastError);
    }

    public void refreshed(final OffsetDateTime at, final Optional<PriceRefreshError> error) {
        this.lastRefreshAt = at;
        this.lastError = error.orElse(null);
    }
}
