package de.schwabe.finanzminister.user;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class LoginThrottleTest {

    private static final String KEY = "192.0.2.1|admin";
    private static final Duration LOCK = Duration.ofMinutes(15);

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-21T12:00:00Z"));
    private final LoginThrottle throttle = new LoginThrottle(3, LOCK, this.clock);

    @Test
    void locksAfterTooManyFailuresUntilTheLockEnds() {
        this.fail(2);
        assertEquals(Optional.empty(), this.throttle.lockedFor(KEY));

        this.fail(1);
        assertEquals(Optional.of(LOCK.plusSeconds(1)), this.throttle.lockedFor(KEY));
        assertEquals(Optional.empty(), this.throttle.lockedFor("192.0.2.2|admin"));

        this.clock.advance(LOCK);
        assertEquals(Optional.empty(), this.throttle.lockedFor(KEY));
        // The count starts again after the lock.
        this.fail(2);
        assertEquals(Optional.empty(), this.throttle.lockedFor(KEY));
    }

    @Test
    void successfulLoginClearsTheCount() {
        this.fail(2);
        this.throttle.recordStatus(KEY, 200);
        this.fail(2);
        assertEquals(Optional.empty(), this.throttle.lockedFor(KEY));
    }

    @Test
    void failuresOutsideTheWindowDoNotAddUp() {
        this.fail(2);
        this.clock.advance(LOCK.plusSeconds(1));
        this.fail(2);
        assertEquals(Optional.empty(), this.throttle.lockedFor(KEY));
    }

    private void fail(final int times) {
        IntStream.range(0, times).forEach(ignored -> this.throttle.recordStatus(KEY, 401));
    }

    private static final class MutableClock extends Clock {

        private Instant now;

        MutableClock(final Instant start) {
            this.now = start;
        }

        void advance(final Duration duration) {
            this.now = this.now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(final ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return this.now;
        }
    }
}
