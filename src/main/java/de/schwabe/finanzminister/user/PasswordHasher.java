package de.schwabe.finanzminister.user;

import jakarta.enterprise.context.ApplicationScoped;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import org.wildfly.security.password.Password;
import org.wildfly.security.password.PasswordFactory;
import org.wildfly.security.password.WildFlyElytronPasswordProvider;
import org.wildfly.security.password.interfaces.BCryptPassword;
import org.wildfly.security.password.spec.EncryptablePasswordSpec;
import org.wildfly.security.password.spec.IteratedSaltedPasswordAlgorithmSpec;
import org.wildfly.security.password.util.ModularCrypt;

/**
 * Hashes and checks passwords as bcrypt in Modular Crypt Format, the format quarkus-security-jpa reads
 * ({@code PasswordType.MCF}). Uses Elytron directly because Quarkus' {@code BcryptUtil} is deprecated for removal.
 */
@ApplicationScoped
public class PasswordHasher {

    private static final int ITERATIONS = 10;
    private static final int SALT_BYTES = BCryptPassword.BCRYPT_SALT_SIZE;

    private final WildFlyElytronPasswordProvider provider = WildFlyElytronPasswordProvider.getInstance();
    private final SecureRandom random = new SecureRandom();

    public String hash(final String password) {
        final byte[] salt = new byte[SALT_BYTES];
        this.random.nextBytes(salt);
        try {
            final PasswordFactory factory = PasswordFactory.getInstance(BCryptPassword.ALGORITHM_BCRYPT, this.provider);
            final Password hashed = factory.generatePassword(new EncryptablePasswordSpec(password.toCharArray(),
                    new IteratedSaltedPasswordAlgorithmSpec(ITERATIONS, salt)));
            return ModularCrypt.encodeAsString(hashed);
        } catch (final GeneralSecurityException e) {
            throw new IllegalStateException("bcrypt is not available", e);
        }
    }

    public boolean matches(final String password, final String hash) {
        try {
            final Password stored = ModularCrypt.decode(hash);
            final PasswordFactory factory = PasswordFactory.getInstance(stored.getAlgorithm(), this.provider);
            return factory.verify(factory.translate(stored), password.toCharArray());
        } catch (final InvalidKeySpecException e) {
            return false;
        } catch (final GeneralSecurityException e) {
            throw new IllegalStateException("bcrypt is not available", e);
        }
    }
}
