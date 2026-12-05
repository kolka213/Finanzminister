package de.schwabe.finanzminister.contract;

import de.schwabe.finanzminister.user.CurrentUser;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.Tuple;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@ApplicationScoped
public class ContractService {

    private final ContractRepository contractRepository;
    private final CurrentUser currentUser;

    public ContractService(final ContractRepository contractRepository, final CurrentUser currentUser) {
        this.contractRepository = contractRepository;
        this.currentUser = currentUser;
    }

    public ContractOverview overview() {
        final Map<Long, Long> counts = this.bookingCounts();
        final List<ContractDto> contracts = this.contractRepository.listSorted(this.currentUser.id()).stream()
                .map(contract -> ContractDto.from(contract, counts.getOrDefault(contract.getId(), 0L)))
                .toList();
        final BigDecimal monthly = contracts.stream()
                .filter(contract -> contract.active() && !contract.ignored())
                .map(ContractDto::monthlyCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ContractOverview(contracts, monthly);
    }

    @Transactional
    public Optional<ContractDto> update(final long id, final UpdateContractRequest request) {
        return this.contractRepository.findByIdAndUser(id, this.currentUser.id())
                .map(contract -> {
                    Optional.ofNullable(request.name()).map(String::strip).ifPresent(contract::setName);
                    Optional.ofNullable(request.ignored()).ifPresent(contract::setIgnored);
                    return ContractDto.from(contract, this.bookingCounts().getOrDefault(contract.getId(), 0L));
                });
    }

    private Map<Long, Long> bookingCounts() {
        return this.contractRepository.getEntityManager()
                .createQuery("select b.contract.id, count(b) from Booking b where b.contract is not null "
                        + "and b.account.user.id = :userId group by b.contract.id", Tuple.class)
                .setParameter("userId", this.currentUser.id())
                .getResultList().stream()
                .collect(Collectors.toMap(row -> row.get(0, Long.class), row -> row.get(1, Long.class)));
    }
}
