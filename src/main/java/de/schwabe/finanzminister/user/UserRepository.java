package de.schwabe.finanzminister.user;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class UserRepository implements PanacheRepository<User> {

    public Optional<User> findByUsername(final String username) {
        return this.find("username", username).firstResultOptional();
    }

    public List<User> listSorted() {
        return this.listAll(Sort.by("username"));
    }
}
