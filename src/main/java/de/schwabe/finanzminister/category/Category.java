package de.schwabe.finanzminister.category;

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
import java.util.Optional;

@Entity
@Table(name = "category")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80, unique = true)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CategoryKind kind;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Category parent;

    @Column(nullable = false, length = 7)
    private String color;

    /** Stable code of a default category, used by the UI to translate its name. */
    @Column(length = 40, unique = true)
    private String code;

    protected Category() {
    }

    public Category(final String name, final CategoryKind kind, final String color) {
        this.name = name;
        this.kind = kind;
        this.color = color;
    }

    public Long getId() {
        return this.id;
    }

    public String getName() {
        return this.name;
    }

    public CategoryKind getKind() {
        return this.kind;
    }

    public Optional<Category> getParent() {
        return Optional.ofNullable(this.parent);
    }

    public String getColor() {
        return this.color;
    }

    public Optional<String> getCode() {
        return Optional.ofNullable(this.code);
    }
}
