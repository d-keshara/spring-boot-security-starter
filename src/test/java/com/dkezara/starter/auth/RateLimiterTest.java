package com.dkezara.starter.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.dkezara.starter.error.TooManyAttemptsException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class RateLimiterTest {

    /** A clock we can move, so the test does not have to wait 15 minutes. */
    private static class TestClock extends Clock {
        Instant now = Instant.parse("2027-01-01T00:00:00Z");
        @Override public Instant instant() { return now; }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
    }

    private final TestClock clock = new TestClock();
    private final RateLimiter limiter = new RateLimiter(clock, Duration.ofMinutes(15), 20, 5);

    @Test
    void theLimitEndsWhenTheWindowEnds() {
        for (int i = 0; i < 5; i++) {
            limiter.countAccount("a");
        }
        assertThatThrownBy(() -> limiter.countAccount("a")).isInstanceOf(TooManyAttemptsException.class);
        limiter.countAccount("b"); // someone else is not affected

        clock.now = clock.now.plus(Duration.ofMinutes(15));
        limiter.countAccount("a");
    }

    @Test
    void oldCountsAreRemovedFromMemory() {
        limiter.countAddress("x");
        limiter.removeOld();
        assertThat(limiter.size()).isEqualTo(1);
        clock.now = clock.now.plus(Duration.ofMinutes(15));
        limiter.removeOld();
        assertThat(limiter.size()).isZero();
    }

    @Test
    void manyRequestsAtOnceCannotPassTheLimit() {
        AtomicInteger allowed = new AtomicInteger();
        IntStream.range(0, 500).parallel().forEach(i -> {
            try {
                limiter.countAccount("a");
                allowed.incrementAndGet();
            } catch (TooManyAttemptsException e) {
                // expected for most of them
            }
        });
        assertThat(allowed).hasValue(5);
    }
}
