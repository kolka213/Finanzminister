package de.schwabe.finanzminister.user;

import io.quarkus.security.jpa.Password;
import io.quarkus.security.jpa.PasswordType;
import io.quarkus.security.jpa.Roles;
import io.quarkus.security.jpa.UserDefinition;
import io.quarkus.security.jpa.Username;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * User of the app, authenticated with HTTP Basic. The password is stored as a bcrypt hash.
 * A user without a password cannot log in; this only applies to the initial admin until the app sets one.
 */
@Entity
@Table(name = "app_user")
@UserDefinition
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Username
    @Column(nullable = false, length = 60, unique = true)
    private String username;

    @Password(PasswordType.MCF)
    @Column(name = "password_hash", length = 100)
    private String passwordHash;

    @Roles
    @Column(nullable = false, length = 20)
    private String role;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected User() {
    }

    public User(final String username, final String passwordHash, final String role) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.createdAt = OffsetDateTime.now();
    }

    public Long getId() {
        return this.id;
    }

    public String getUsername() {
        return this.username;
    }

    /**
     * Not named {@code getPasswordHash}: quarkus-security-jpa would call such a getter and expects a String.
     */
    public Optional<String> passwordHash() {
        return Optional.ofNullable(this.passwordHash);
    }

    public void setPasswordHash(final String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getRole() {
        return this.role;
    }

    public boolean isAdmin() {
        return Role.ADMIN.equals(this.role);
    }

    public OffsetDateTime getCreatedAt() {
        return this.createdAt;
    }
}
