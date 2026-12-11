package de.schwabe.finanzminister.importer;

import de.schwabe.finanzminister.account.Account;
import de.schwabe.finanzminister.account.AccountRepository;
import de.schwabe.finanzminister.booking.Booking;
import de.schwabe.finanzminister.booking.BookingRepository;
import de.schwabe.finanzminister.common.ErrorCode;
import de.schwabe.finanzminister.common.ResourceNotFoundException;
import de.schwabe.finanzminister.contract.ContractDetectionService;
import de.schwabe.finanzminister.refund.RefundService;
import de.schwabe.finanzminister.rule.CategorizationService;
import de.schwabe.finanzminister.user.CurrentUser;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.transaction.Transactional;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@ApplicationScoped
public class ImportService {

    private final AccountRepository accountRepository;
    private final BookingRepository bookingRepository;
    private final CategorizationService categorizationService;
    private final ContractDetectionService contractDetectionService;
    private final RefundService refundService;
    private final Instance<BookingParser> parsers;
    private final CurrentUser currentUser;

    public ImportService(final AccountRepository accountRepository, final BookingRepository bookingRepository,
            final CategorizationService categorizationService,
            final ContractDetectionService contractDetectionService, final RefundService refundService,
            final Instance<BookingParser> parsers, final CurrentUser currentUser) {
        this.accountRepository = accountRepository;
        this.bookingRepository = bookingRepository;
        this.categorizationService = categorizationService;
        this.contractDetectionService = contractDetectionService;
        this.refundService = refundService;
        this.parsers = parsers;
        this.currentUser = currentUser;
    }

    @Transactional
    public ImportResult importFile(final long accountId, final InputStream input) {
        final long userId = this.currentUser.id();
        final Account account = this.accountRepository.findByIdAndUser(accountId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.ACCOUNT_NOT_FOUND));
        final BookingParser parser = this.parsers.stream()
                .filter(candidate -> candidate.format() == account.getBankFormat())
                .findFirst()
                .orElseThrow(() -> new ImportException(ErrorCode.IMPORT_FORMAT_MISSING));

        final List<ParsedBooking> parsed = parser.parse(input);
        if (parsed.isEmpty()) {
            return new ImportResult(0, 0, 0, 0, 0);
        }

        final LocalDate from = parsed.stream().map(ParsedBooking::bookingDate)
                .min(Comparator.naturalOrder()).orElseThrow();
        final LocalDate to = parsed.stream().map(ParsedBooking::bookingDate)
                .max(Comparator.naturalOrder()).orElseThrow();
        final int pendingReplaced = (int) this.bookingRepository.deletePending(accountId, from, to);
        this.bookingRepository.flush();

        final Set<String> existing = this.bookingRepository.fingerprints(accountId);
        final Map<String, Integer> occurrences = new HashMap<>();
        final CategorizationService.Categorizer categorizer = this.categorizationService.newCategorizer(userId);

        final Map<Boolean, List<FingerprintedBooking>> partitioned = parsed.stream()
                .map(booking -> new FingerprintedBooking(booking,
                        Fingerprint.of(booking, occurrences.merge(Fingerprint.baseOf(booking), 1, Integer::sum))))
                .collect(Collectors.partitioningBy(candidate -> existing.add(candidate.fingerprint())));
        final List<Booking> created = partitioned.get(true).stream()
                .map(candidate -> this.toEntity(account, candidate))
                .toList();
        partitioned.get(false).forEach(candidate -> this.refreshSecurityTrade(accountId, candidate));

        created.forEach(categorizer::apply);
        this.bookingRepository.persist(created);
        // Replaced pending bookings may have been part of a refund link.
        this.refundService.recalculate(userId);
        this.contractDetectionService.detect(userId);

        final int uncategorized = (int) created.stream().filter(booking -> booking.getCategory().isEmpty()).count();
        return new ImportResult(parsed.size(), created.size(), parsed.size() - created.size(), pendingReplaced,
                uncategorized);
    }

    private Booking toEntity(final Account account, final FingerprintedBooking candidate) {
        final ParsedBooking parsed = candidate.booking();
        final Booking booking = new Booking(account, parsed.bookingDate(), parsed.amount(), parsed.status(),
                candidate.fingerprint());
        booking.setValueDate(parsed.valueDate());
        booking.setCurrency(parsed.currency());
        booking.setBookingText(ParseSupport.truncate(parsed.bookingText(), 80));
        booking.setPurpose(parsed.purpose());
        booking.setCounterpartyName(ParseSupport.truncate(parsed.counterpartyName(), 200));
        booking.setCounterpartyIban(parsed.counterpartyIban());
        booking.setCounterpartyBic(parsed.counterpartyBic());
        booking.setCreditorId(ParseSupport.truncate(parsed.creditorId(), 40));
        booking.setMandateReference(ParseSupport.truncate(parsed.mandateReference(), 80));
        booking.setEndToEndReference(ParseSupport.truncate(parsed.endToEndReference(), 80));
        booking.setMccCode(ParseSupport.truncate(parsed.mccCode(), 4));
        parsed.securityTradeOptional().ifPresent(trade -> this.applySecurityTrade(booking, trade));
        return booking;
    }

    /**
     * A re-import updates the trade data of known bookings, so bookings imported before securities trades were
     * recognized, or with quantities rounded by an older version, get the current data.
     */
    private void refreshSecurityTrade(final long accountId, final FingerprintedBooking candidate) {
        candidate.booking().securityTradeOptional()
                .ifPresent(trade -> this.bookingRepository.findByFingerprint(accountId, candidate.fingerprint())
                        .ifPresent(booking -> this.applySecurityTrade(booking, trade)));
    }

    private void applySecurityTrade(final Booking booking, final ParsedBooking.SecurityTrade trade) {
        booking.setSecurityTrade(trade.isin(), ParseSupport.truncate(trade.name(), 200), trade.quantity(),
                trade.unitPrice());
    }

    private record FingerprintedBooking(ParsedBooking booking, String fingerprint) {
    }
}
