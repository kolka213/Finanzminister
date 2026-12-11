package de.schwabe.finanzminister.portfolio.price;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * Cached symbol of a security at a provider, shared by all users. Without a symbol the provider has no euro
 * listing of the ISIN.
 */
@Entity
@Table(name = "security_symbol")
public class SecuritySymbol {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PriceProviderType provider;

    @Column(nullable = false, length = 12)
    private String isin;

    @Column(length = 40)
    private String symbol;

    @Column(name = "resolved_at", nullable = false)
    private OffsetDateTime resolvedAt;

    protected SecuritySymbol() {
    }

    public SecuritySymbol(final PriceProviderType provider, final String isin, final Optional<String> symbol,
            final OffsetDateTime resolvedAt) {
        this.provider = provider;
        this.isin = isin;
        this.symbol = symbol.orElse(null);
        this.resolvedAt = resolvedAt;
    }

    public Long getId() {
        return this.id;
    }

    public PriceProviderType getProvider() {
        return this.provider;
    }

    public String getIsin() {
        return this.isin;
    }

    public Optional<String> getSymbol() {
        return Optional.ofNullable(this.symbol);
    }

    public OffsetDateTime getResolvedAt() {
        return this.resolvedAt;
    }

    public void resolved(final Optional<String> symbol, final OffsetDateTime at) {
        this.symbol = symbol.orElse(null);
        this.resolvedAt = at;
    }
}
