package de.schwabe.finanzminister.user;

import io.quarkus.security.UnauthorizedException;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.enterprise.context.RequestScoped;
import java.util.Optional;

/**
 * The user of the current request. All data queries are restricted to this user.
 */
@RequestScoped
public class CurrentUser {

    private final SecurityIdentity identity;
    private final UserRepository userRepository;
    private Optional<User> user = Optional.empty();

    public CurrentUser(final SecurityIdentity identity, final UserRepository userRepository) {
        this.identity = identity;
        this.userRepository = userRepository;
    }

    public User get() {
        this.user = this.user
                .or(() -> Optional.of(this.identity)
                        .filter(current -> !current.isAnonymous())
                        .flatMap(current -> this.userRepository.findByUsername(current.getPrincipal().getName())));
        return this.user.orElseThrow(UnauthorizedException::new);
    }

    public long id() {
        return this.get().getId();
    }

    public boolean isAdmin() {
        return this.get().isAdmin();
    }

    /**
     * Managed reference to the user for new entities, without loading it again.
     */
    public User reference() {
        return this.userRepository.getEntityManager().getReference(User.class, this.id());
    }
}
