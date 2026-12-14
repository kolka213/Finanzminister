package de.schwabe.finanzminister.account;

import de.schwabe.finanzminister.booking.BookingStatus;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;
import java.time.LocalDate;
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

    /**
     * Accounts that count towards net worth, the balance history and the forecast.
     */
    public List<Account> listIncludedInNetWorth(final long userId) {
        return this.list("user.id = ?1 and excludedFromNetWorth = false", Sort.by("id"), userId);
    }

    public Optional<Account> findByIdAndUser(final long id, final long userId) {
        return this.find("id = ?1 and user.id = ?2", id, userId).firstResultOptional();
    }

    public Optional<Account> findByIban(final String iban, final long userId) {
        return this.find("iban = ?1 and user.id = ?2", iban, userId).firstResultOptional();
    }

    /**
     * Balance of the account on the given date, calculated backwards or forwards from its reference balance
     * using the booked transactions; empty if the account has no balance set.
     */
    public Optional<BigDecimal> balanceAt(final Account account, final LocalDate date) {
        return account.getBalance().flatMap(reference -> account.getBalanceDate().map(referenceDate -> {
            final boolean forward = date.isAfter(referenceDate);
            final BigDecimal between = this.getEntityManager().createQuery("""
                            select coalesce(sum(b.amount), 0) from Booking b
                            where b.account.id = :account and b.status = :booked
                                and b.bookingDate > :start and b.bookingDate <= :end
                            """, BigDecimal.class)
                    .setParameter("account", account.getId())
                    .setParameter("booked", BookingStatus.BOOKED)
                    .setParameter("start", forward ? referenceDate : date)
                    .setParameter("end", forward ? date : referenceDate)
                    .getSingleResult();
            return forward ? reference.add(between) : reference.subtract(between);
        }));
    }
}
