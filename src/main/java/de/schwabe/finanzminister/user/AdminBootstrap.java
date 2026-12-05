package de.schwabe.finanzminister.user;

import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.transaction.Transactional;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Gives the initial admin (created by migration V7 without a password) a password at startup:
 * the configured {@code finanzminister.admin.password}, otherwise a random one that is logged once.
 * An admin that already has a password is left unchanged.
 */
@ApplicationScoped
public class AdminBootstrap {

    static final String ADMIN_USERNAME = "admin";
    private static final Logger LOG = Logger.getLogger(AdminBootstrap.class);

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final Optional<String> configuredPassword;

    public AdminBootstrap(final UserRepository userRepository, final PasswordHasher passwordHasher,
            @ConfigProperty(name = "finanzminister.admin.password") final Optional<String> configuredPassword) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.configuredPassword = configuredPassword;
    }

    @Transactional
    void onStart(@Observes final StartupEvent event) {
        this.userRepository.findByUsername(ADMIN_USERNAME)
                .filter(admin -> admin.passwordHash().isEmpty())
                .ifPresent(admin -> admin.setPasswordHash(this.passwordHasher.hash(this.initialPassword())));
    }

    private String initialPassword() {
        return this.configuredPassword
                .filter(password -> !password.isBlank())
                .orElseGet(() -> {
                    final byte[] random = new byte[12];
                    new SecureRandom().nextBytes(random);
                    final String generated = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
                    LOG.warnf("Initial login: user '%s', password '%s'. Change it after the first login.",
                            ADMIN_USERNAME, generated);
                    return generated;
                });
    }
}
