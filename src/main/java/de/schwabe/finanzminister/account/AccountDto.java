package de.schwabe.finanzminister.account;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import org.jetbrains.annotations.Nullable;

public record AccountDto(Long id, String name, @Nullable String iban, BankFormat bankFormat, String currency,
        OffsetDateTime createdAt, @Nullable BigDecimal balance, @Nullable LocalDate balanceDate,
        boolean excludedFromNetWorth) {

    public static AccountDto from(final Account account) {
        return new AccountDto(account.getId(), account.getName(), account.getIban().orElse(null),
                account.getBankFormat(), account.getCurrency(), account.getCreatedAt(),
                account.getBalance().orElse(null), account.getBalanceDate().orElse(null),
                account.isExcludedFromNetWorth());
    }
}
