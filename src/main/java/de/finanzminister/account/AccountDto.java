package de.finanzminister.account;

import java.time.OffsetDateTime;

public record AccountDto(Long id, String name, String iban, BankFormat bankFormat, String currency,
        OffsetDateTime createdAt) {

    public static AccountDto from(final Account account) {
        return new AccountDto(account.getId(), account.getName(), account.getIban().orElse(null),
                account.getBankFormat(), account.getCurrency(), account.getCreatedAt());
    }
}
