package de.schwabe.finanzminister.contract;

import de.schwabe.finanzminister.booking.BookingRepository;
import de.schwabe.finanzminister.category.CategoryKind;
import de.schwabe.finanzminister.category.CategoryRepository;
import de.schwabe.finanzminister.user.User;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Stores detected contracts and links their bookings.
 * Contracts the user renamed or hid keep their settings.
 */
@ApplicationScoped
public class ContractDetectionService {

    private final BookingRepository bookingRepository;
    private final ContractRepository contractRepository;
    private final CategoryRepository categoryRepository;
    private final Clock clock;
    private final ContractDetector detector = new ContractDetector();

    public ContractDetectionService(final BookingRepository bookingRepository,
            final ContractRepository contractRepository, final CategoryRepository categoryRepository) {
        this.bookingRepository = bookingRepository;
        this.contractRepository = contractRepository;
        this.categoryRepository = categoryRepository;
        this.clock = Clock.systemDefaultZone();
    }

    /**
     * Detects contracts in the user's bookings.
     *
     * @return number of detected contracts
     */
    @Transactional
    public int detect(final long userId) {
        final List<ContractCandidate> candidates = this.detector.detect(this.loadPayments(userId));
        final LocalDate today = LocalDate.now(this.clock);
        final User user = this.contractRepository.getEntityManager().getReference(User.class, userId);
        candidates.forEach(candidate -> this.store(user, candidate, today));
        return candidates.size();
    }

    private void store(final User user, final ContractCandidate candidate, final LocalDate today) {
        final Contract contract = this.contractRepository.findByDetectionKey(user.getId(), candidate.key())
                .orElseGet(() -> {
                    final Contract created = new Contract(user, candidate.key(), candidate.name(),
                            candidate.expectedAmount(), candidate.interval());
                    candidate.counterpartyName().ifPresent(created::setCounterpartyName);
                    candidate.creditorId().ifPresent(created::setCreditorId);
                    candidate.mandateReference().ifPresent(created::setMandateReference);
                    return created;
                });
        contract.setExpectedAmount(candidate.expectedAmount());
        contract.setBillingInterval(candidate.interval());
        contract.setSeen(candidate.firstSeen(), candidate.lastSeen());
        contract.setActive(!candidate.lastSeen()
                .plusDays(candidate.interval().typicalDays() * 3L / 2L)
                .isBefore(today));
        if (contract.getCategory().isEmpty()) {
            candidate.categoryId()
                    .flatMap(this.categoryRepository::findByIdOptional)
                    .ifPresent(contract::setCategory);
        }
        this.contractRepository.persist(contract);
        this.bookingRepository.update("contract = ?1 where id in ?2", contract, candidate.bookingIds());
    }

    private List<Payment> loadPayments(final long userId) {
        final EntityManager em = this.bookingRepository.getEntityManager();
        return em.createQuery("""
                        select new de.schwabe.finanzminister.contract.Payment(b.id, coalesce(b.valueDate, b.bookingDate), b.amount,
                            b.counterpartyName, b.counterpartyIban, b.purpose, b.creditorId, b.mandateReference, c.id)
                        from Booking b left join b.category c
                        where b.account.user.id = :userId and b.amount < 0 and (c is null or c.kind <> :transfer)
                        """, Payment.class)
                .setParameter("userId", userId)
                .setParameter("transfer", CategoryKind.TRANSFER)
                .getResultList();
    }
}
