package de.finanzminister.contract;

import de.finanzminister.booking.BookingRepository;
import de.finanzminister.category.CategoryKind;
import de.finanzminister.category.CategoryRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Speichert erkannte Verträge und verknüpft die zugehörigen Umsätze.
 * Vom Nutzer umbenannte oder ausgeblendete Verträge behalten ihre Einstellungen.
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
     * @return Anzahl der erkannten Verträge
     */
    @Transactional
    public int detect() {
        final List<ContractCandidate> candidates = this.detector.detect(this.loadPayments());
        final LocalDate today = LocalDate.now(this.clock);
        candidates.forEach(candidate -> this.store(candidate, today));
        return candidates.size();
    }

    private void store(final ContractCandidate candidate, final LocalDate today) {
        final Contract contract = this.contractRepository.findByDetectionKey(candidate.key())
                .orElseGet(() -> {
                    final Contract created = new Contract(candidate.key(), candidate.name(),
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

    private List<Payment> loadPayments() {
        final EntityManager em = this.bookingRepository.getEntityManager();
        return em.createQuery("""
                        select new de.finanzminister.contract.Payment(b.id, coalesce(b.valueDate, b.bookingDate), b.amount,
                            b.counterpartyName, b.counterpartyIban, b.purpose, b.creditorId, b.mandateReference, c.id)
                        from Booking b left join b.category c
                        where b.amount < 0 and (c is null or c.kind <> :transfer)
                        """, Payment.class)
                .setParameter("transfer", CategoryKind.TRANSFER)
                .getResultList();
    }
}
