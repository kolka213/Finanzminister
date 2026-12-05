package de.schwabe.finanzminister.account;

import de.schwabe.finanzminister.booking.BookingStatus;
import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Calculates an account's balance on any day from its reference balance and the booked transactions in between.
 */
@ApplicationScoped
public class AccountBalanceCalculator {

    private final AccountRepository accountRepository;

    public AccountBalanceCalculator(final AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    /**
     * @param account an account with a balance set
     */
    public BigDecimal balanceAt(final Account account, final LocalDate date) {
        final BigDecimal reference = account.getBalance().orElseThrow();
        final LocalDate referenceDate = account.getBalanceDate().orElseThrow();
        final boolean forward = date.isAfter(referenceDate);
        final BigDecimal between = this.accountRepository.getEntityManager().createQuery("""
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
    }
}
