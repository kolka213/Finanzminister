package de.schwabe.finanzminister.user;

import io.quarkus.vertx.http.runtime.filters.Filters;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.core.net.SocketAddress;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Slows down password guessing against the HTTP Basic login.
 * <p>
 * Failed logins are counted per client address and username. After {@code finanzminister.login.max-failures}
 * failures within {@code finanzminister.login.lock-duration}, that pair is answered with {@code 429} for the same
 * duration, even with the right password, before the password is checked at all. A successful login clears the
 * count. Other addresses can still log in with the same username, so a locked-out attacker cannot lock out the
 * owner. Behind a reverse proxy set {@code quarkus.http.proxy.proxy-address-forwarding=true}, otherwise every
 * client has the proxy's address.
 */
@ApplicationScoped
public class LoginThrottle {

    /** Runs before Quarkus checks the credentials (authentication filter priority 200). */
    private static final int BEFORE_AUTHENTICATION = 500;
    /** Upper bound for tracked address/username pairs, so that random usernames cannot fill the memory. */
    private static final int MAX_TRACKED = 10_000;
    private static final String BASIC_PREFIX = "basic ";

    private final int maxFailures;
    private final Duration lockDuration;
    private final Clock clock;
    private final ConcurrentMap<String, Failures> failures = new ConcurrentHashMap<>();

    @Inject
    public LoginThrottle(@ConfigProperty(name = "finanzminister.login.max-failures", defaultValue = "10")
            final int maxFailures,
            @ConfigProperty(name = "finanzminister.login.lock-duration", defaultValue = "15M")
            final Duration lockDuration) {
        this(maxFailures, lockDuration, Clock.systemUTC());
    }

    LoginThrottle(final int maxFailures, final Duration lockDuration, final Clock clock) {
        this.maxFailures = maxFailures;
        this.lockDuration = lockDuration;
        this.clock = clock;
    }

    void register(@Observes final Filters filters) {
        filters.register(this::guard, BEFORE_AUTHENTICATION);
    }

    private void guard(final RoutingContext context) {
        final Optional<String> key = this.keyOf(context.request());
        key.flatMap(this::lockedFor).ifPresentOrElse(
                retryAfter -> context.response()
                        .setStatusCode(429)
                        .putHeader("Retry-After", String.valueOf(retryAfter.toSeconds()))
                        .end(),
                () -> {
                    key.ifPresent(candidate -> context.addHeadersEndHandler(
                            ignored -> this.recordStatus(candidate, context.response().getStatusCode())));
                    context.next();
                });
    }

    /**
     * The time until the lock of this address/username pair ends; empty if it is not locked.
     */
    Optional<Duration> lockedFor(final String key) {
        final Instant now = this.clock.instant();
        return Optional.ofNullable(this.failures.get(key))
                .flatMap(Failures::lockedUntil)
                .filter(until -> until.isAfter(now))
                .map(until -> Duration.between(now, until).plusSeconds(1).withNanos(0));
    }

    /**
     * Counts a {@code 401} as a failed login; any other status means the credentials were accepted.
     */
    void recordStatus(final String key, final int status) {
        if (status != 401) {
            this.failures.remove(key);
            return;
        }
        final Instant now = this.clock.instant();
        if (this.failures.size() >= MAX_TRACKED) {
            this.failures.values().removeIf(entry -> entry.expired(now, this.lockDuration));
        }
        this.failures.compute(key, (ignored, previous) -> Optional.ofNullable(previous)
                .filter(entry -> !entry.expired(now, this.lockDuration))
                .map(entry -> entry.next(now, this.maxFailures, this.lockDuration))
                .orElseGet(() -> Failures.first(now, this.maxFailures, this.lockDuration)));
    }

    private Optional<String> keyOf(final HttpServerRequest request) {
        return Optional.ofNullable(request.getHeader("Authorization"))
                .filter(header -> header.toLowerCase(Locale.ROOT).startsWith(BASIC_PREFIX))
                .flatMap(header -> LoginThrottle.usernameOf(header.substring(BASIC_PREFIX.length()).strip()))
                .map(username -> Optional.ofNullable(request.remoteAddress())
                        .map(SocketAddress::hostAddress)
                        .orElse("unknown") + "|" + username);
    }

    private static Optional<String> usernameOf(final String credentials) {
        try {
            final String decoded = new String(Base64.getDecoder().decode(credentials), StandardCharsets.UTF_8);
            return Optional.of(decoded.indexOf(':'))
                    .filter(colon -> colon >= 0)
                    .map(colon -> decoded.substring(0, colon));
        } catch (final IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /**
     * Failed logins of one address/username pair since {@code firstFailure}.
     */
    private record Failures(int count, Instant firstFailure, Optional<Instant> lockedUntil) {

        static Failures first(final Instant now, final int maxFailures, final Duration lockDuration) {
            return new Failures(0, now, Optional.empty()).next(now, maxFailures, lockDuration);
        }

        Failures next(final Instant now, final int maxFailures, final Duration lockDuration) {
            final int failed = this.count() + 1;
            final Optional<Instant> lock = Optional.of(failed)
                    .filter(total -> total >= maxFailures)
                    .map(total -> now.plus(lockDuration));
            return new Failures(failed, this.firstFailure(), lock);
        }

        /** Neither counting nor locking anymore: the window and any lock have ended. */
        boolean expired(final Instant now, final Duration lockDuration) {
            return !this.firstFailure().plus(lockDuration).isAfter(now)
                    && this.lockedUntil().filter(until -> until.isAfter(now)).isEmpty();
        }
    }
}
