package de.schwabe.finanzminister.rule;

import de.schwabe.finanzminister.user.User;
import de.schwabe.finanzminister.user.UserRepository;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.transaction.Transactional;
import org.jboss.logging.Logger;

/**
 * Applies the current rules to all automatically categorized bookings at startup. New default rules from a
 * migration and fixes in the categorization then also reach bookings imported with an older version.
 * Manually categorized bookings stay unchanged.
 */
@ApplicationScoped
public class RecategorizeOnStartup {

    private static final Logger LOG = Logger.getLogger(RecategorizeOnStartup.class);

    private final UserRepository userRepository;
    private final CategorizationService categorizationService;

    public RecategorizeOnStartup(final UserRepository userRepository,
            final CategorizationService categorizationService) {
        this.userRepository = userRepository;
        this.categorizationService = categorizationService;
    }

    @Transactional
    void onStart(@Observes final StartupEvent event) {
        final int changed = this.userRepository.listAll().stream()
                .map(User::getId)
                .mapToInt(this.categorizationService::recategorizeAll)
                .sum();
        if (changed > 0) {
            LOG.infof("Recategorized %d bookings with the current rules.", changed);
        }
    }
}
