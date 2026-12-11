package de.schwabe.finanzminister.portfolio;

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
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * Price of a security on one day, entered by the user or fetched from their market data provider.
 */
@Entity
@Table(name = "security_price")
public class SecurityPrice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false, length = 12)
    private String isin;

    @Column(name = "price_date", nullable = false)
    private LocalDate priceDate;

    @Column(nullable = false, precision = 19, scale = 6)
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PriceSource source;

    @Column(name = "fetched_at")
    private OffsetDateTime fetchedAt;

    protected SecurityPrice() {
    }

    private SecurityPrice(final User user, final String isin, final LocalDate priceDate, final BigDecimal price,
            final PriceSource source, final OffsetDateTime fetchedAt) {
        this.user = user;
        this.isin = isin;
        this.priceDate = priceDate;
        this.price = price;
        this.source = source;
        this.fetchedAt = fetchedAt;
    }

    public static SecurityPrice manual(final User user, final String isin, final LocalDate priceDate,
            final BigDecimal price) {
        return new SecurityPrice(user, isin, priceDate, price, PriceSource.MANUAL, null);
    }

    public static SecurityPrice market(final User user, final String isin, final LocalDate priceDate,
            final BigDecimal price, final OffsetDateTime fetchedAt) {
        return new SecurityPrice(user, isin, priceDate, price, PriceSource.MARKET, fetchedAt);
    }

    public Long getId() {
        return this.id;
    }

    public User getUser() {
        return this.user;
    }

    public String getIsin() {
        return this.isin;
    }

    public LocalDate getPriceDate() {
        return this.priceDate;
    }

    public BigDecimal getPrice() {
        return this.price;
    }

    public PriceSource getSource() {
        return this.source;
    }

    /**
     * When a market price was last fetched; empty for the user's own prices.
     */
    public Optional<OffsetDateTime> getFetchedAt() {
        return Optional.ofNullable(this.fetchedAt);
    }

    /**
     * Replaces the price with the user's own price.
     */
    public void updateManual(final BigDecimal price) {
        this.price = price;
        this.source = PriceSource.MANUAL;
        this.fetchedAt = null;
    }

    /**
     * Replaces the price with a market price fetched at the given time.
     */
    public void updateMarket(final BigDecimal price, final OffsetDateTime fetchedAt) {
        this.price = price;
        this.source = PriceSource.MARKET;
        this.fetchedAt = fetchedAt;
    }
}
