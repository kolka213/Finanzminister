package de.finanzminister.rule;

import de.finanzminister.category.Category;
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

/**
 * Regel, die Umsätze anhand eines Feldes automatisch einer Kategorie zuordnet.
 * Niedrigere Priorität gewinnt.
 */
@Entity
@Table(name = "category_rule")
public class CategoryRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RuleField field;

    @Enumerated(EnumType.STRING)
    @Column(name = "match_type", nullable = false, length = 20)
    private MatchType matchType;

    @Column(nullable = false, length = 200)
    private String pattern;

    @Column(nullable = false)
    private int priority = 100;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected CategoryRule() {
    }

    public CategoryRule(final Category category, final RuleField field, final MatchType matchType,
            final String pattern, final int priority) {
        this.category = category;
        this.field = field;
        this.matchType = matchType;
        this.pattern = pattern;
        this.priority = priority;
        this.createdAt = OffsetDateTime.now();
    }

    public Long getId() {
        return this.id;
    }

    public Category getCategory() {
        return this.category;
    }

    public void setCategory(final Category category) {
        this.category = category;
    }

    public RuleField getField() {
        return this.field;
    }

    public MatchType getMatchType() {
        return this.matchType;
    }

    public String getPattern() {
        return this.pattern;
    }

    public int getPriority() {
        return this.priority;
    }

    public OffsetDateTime getCreatedAt() {
        return this.createdAt;
    }
}
