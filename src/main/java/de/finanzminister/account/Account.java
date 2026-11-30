package de.finanzminister.account;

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

@Entity
@Table(name = "account")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 34, unique = true)
    private String iban;

    @Enumerated(EnumType.STRING)
    @Column(name = "bank_format", nullable = false, length = 40)
    private BankFormat bankFormat;

    @Column(nullable = false, length = 3)
    private String currency = "EUR";

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected Account() {
    }

    public Account(final String name, final String iban, final BankFormat bankFormat) {
        this.name = name;
        this.iban = iban;
        this.bankFormat = bankFormat;
        this.createdAt = OffsetDateTime.now();
    }

    public Long getId() {
        return this.id;
    }

    public String getName() {
        return this.name;
    }

    public void setName(final String name) {
        this.name = name;
    }

    public Optional<String> getIban() {
        return Optional.ofNullable(this.iban);
    }

    public BankFormat getBankFormat() {
        return this.bankFormat;
    }

    public String getCurrency() {
        return this.currency;
    }

    public OffsetDateTime getCreatedAt() {
        return this.createdAt;
    }
}
