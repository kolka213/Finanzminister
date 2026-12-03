package de.finanzminister.account;

import de.finanzminister.common.ConflictException;
import de.finanzminister.common.ErrorCode;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class AccountService {

    private final AccountRepository accountRepository;

    public AccountService(final AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    public List<AccountDto> listAll() {
        return this.accountRepository.listAll().stream()
                .map(AccountDto::from)
                .toList();
    }

    public Optional<AccountDto> findById(final long id) {
        return this.accountRepository.findByIdOptional(id).map(AccountDto::from);
    }

    @Transactional
    public AccountDto create(final CreateAccountRequest request) {
        final CreateAccountRequest normalized = request.normalized();
        Optional.ofNullable(normalized.iban())
                .flatMap(this.accountRepository::findByIban)
                .ifPresent(existing -> {
                    throw new ConflictException(ErrorCode.ACCOUNT_IBAN_EXISTS);
                });
        final Account account = new Account(normalized.name(), normalized.iban(), normalized.bankFormat());
        this.accountRepository.persist(account);
        return AccountDto.from(account);
    }

    @Transactional
    public Optional<AccountDto> updateBalance(final long id, final UpdateBalanceRequest request) {
        return this.accountRepository.findByIdOptional(id)
                .map(account -> {
                    account.setBalance(request.balance(),
                            Optional.ofNullable(request.balanceDate()).orElseGet(LocalDate::now));
                    return AccountDto.from(account);
                });
    }

    @Transactional
    public boolean delete(final long id) {
        return this.accountRepository.deleteById(id);
    }
}
