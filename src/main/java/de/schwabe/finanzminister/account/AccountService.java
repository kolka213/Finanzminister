package de.schwabe.finanzminister.account;

import de.schwabe.finanzminister.common.ConflictException;
import de.schwabe.finanzminister.common.ErrorCode;
import de.schwabe.finanzminister.refund.RefundService;
import de.schwabe.finanzminister.rule.CategorizationService;
import de.schwabe.finanzminister.user.CurrentUser;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class AccountService {

    private final AccountRepository accountRepository;
    private final CategorizationService categorizationService;
    private final RefundService refundService;
    private final CurrentUser currentUser;

    public AccountService(final AccountRepository accountRepository,
            final CategorizationService categorizationService,
            final RefundService refundService, final CurrentUser currentUser) {
        this.accountRepository = accountRepository;
        this.categorizationService = categorizationService;
        this.refundService = refundService;
        this.currentUser = currentUser;
    }

    public List<AccountDto> listAll() {
        return this.accountRepository.listByUser(this.currentUser.id()).stream()
                .map(AccountDto::from)
                .toList();
    }

    public Optional<AccountDto> findById(final long id) {
        return this.accountRepository.findByIdAndUser(id, this.currentUser.id()).map(AccountDto::from);
    }

    @Transactional
    public AccountDto create(final CreateAccountRequest request) {
        final CreateAccountRequest normalized = request.normalized();
        Optional.ofNullable(normalized.iban())
                .flatMap(iban -> this.accountRepository.findByIban(iban, this.currentUser.id()))
                .ifPresent(existing -> {
                    throw new ConflictException(ErrorCode.ACCOUNT_IBAN_EXISTS);
                });
        final Account account = new Account(this.currentUser.reference(), normalized.name(), normalized.iban(), normalized.bankFormat());
        this.accountRepository.persist(account);
        this.recategorizeForOwnIbans();
        return AccountDto.from(account);
    }

    @Transactional
    public Optional<AccountDto> updateBalance(final long id, final UpdateBalanceRequest request) {
        return this.accountRepository.findByIdAndUser(id, this.currentUser.id())
                .map(account -> {
                    account.setBalance(request.balance(),
                            Optional.ofNullable(request.balanceDate()).orElseGet(LocalDate::now));
                    return AccountDto.from(account);
                });
    }

    @Transactional
    public Optional<AccountDto> updateNetWorthExclusion(final long id, final UpdateNetWorthExclusionRequest request) {
        return this.accountRepository.findByIdAndUser(id, this.currentUser.id())
                .map(account -> {
                    account.setExcludedFromNetWorth(request.excluded());
                    return AccountDto.from(account);
                });
    }

    @Transactional
    public boolean delete(final long id) {
        return this.accountRepository.findByIdAndUser(id, this.currentUser.id())
                .map(account -> {
                    this.accountRepository.delete(account);
                    this.recategorizeForOwnIbans();
                    // Links that lost their expenses or refunds with the account are recalculated or removed.
                    this.refundService.recalculate(this.currentUser.id());
                    return true;
                })
                .orElse(false);
    }

    /**
     * Transfers between own accounts are recognized by the account IBANs. Bookings imported before another
     * account existed are recategorized, so payments to that account become transfers (or stop being ones).
     */
    private void recategorizeForOwnIbans() {
        this.accountRepository.flush();
        this.categorizationService.recategorizeAll(this.currentUser.id());
    }
}
