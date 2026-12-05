package de.schwabe.finanzminister.portfolio;

import de.schwabe.finanzminister.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Price of a security on one day, entered by the user.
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

    protected SecurityPrice() {
    }

    public SecurityPrice(final User user, final String isin, final LocalDate priceDate, final BigDecimal price) {
        this.user = user;
        this.isin = isin;
        this.priceDate = priceDate;
        this.price = price;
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

    public void setPrice(final BigDecimal price) {
        this.price = price;
    }
}
