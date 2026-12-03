package de.finanzminister.budget;

import de.finanzminister.category.Category;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Monatliches Ausgabenlimit für eine Kategorie.
 */
@Entity
@Table(name = "budget")
public class Budget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", unique = true)
    private Category category;

    @Column(name = "monthly_limit", nullable = false, precision = 15, scale = 2)
    private BigDecimal monthlyLimit;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected Budget() {
    }

    public Budget(final Category category, final BigDecimal monthlyLimit) {
        this.category = category;
        this.monthlyLimit = monthlyLimit;
        this.createdAt = OffsetDateTime.now();
    }

    public Long getId() {
        return this.id;
    }

    public Category getCategory() {
        return this.category;
    }

    public BigDecimal getMonthlyLimit() {
        return this.monthlyLimit;
    }

    public void setMonthlyLimit(final BigDecimal monthlyLimit) {
        this.monthlyLimit = monthlyLimit;
    }

    public OffsetDateTime getCreatedAt() {
        return this.createdAt;
    }
}
