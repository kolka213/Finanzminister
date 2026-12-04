package de.schwabe.finanzminister.account;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;

/**
 * Accounts are always looked up for one user, so nobody can read or change another user's accounts.
 */
@ApplicationScoped
public class AccountRepository implements PanacheRepository<Account> {

    public List<Account> listByUser(final long userId) {
        return this.list("user.id", Sort.by("id"), userId);
    }

    public Optional<Account> findByIdAndUser(final long id, final long userId) {
        return this.find("id = ?1 and user.id = ?2", id, userId).firstResultOptional();
    }

    public Optional<Account> findByIban(final String iban, final long userId) {
        return this.find("iban = ?1 and user.id = ?2", iban, userId).firstResultOptional();
    }
}
