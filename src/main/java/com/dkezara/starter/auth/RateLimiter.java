package com.dkezara.starter.auth;

import com.dkezara.starter.error.TooManyAttemptsException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Counts attempts in a fixed time window. The counts are in memory, for one server only. */
@Component
public class RateLimiter {

    private record Count(Instant endsAt, int attempts) { }

    private final ConcurrentHashMap<String, Count> counts = new ConcurrentHashMap<>();
    private final Clock clock;
    private final Duration window;
    private final int perAddress;
    private final int perAccount;

    RateLimiter(Clock clock,
                @Value("${app.rate-limit.window}") Duration window,
                @Value("${app.rate-limit.per-address}") int perAddress,
                @Value("${app.rate-limit.per-account}") int perAccount) {
        this.clock = clock;
        this.window = window;
        this.perAddress = perAddress;
        this.perAccount = perAccount;
    }

    public void countAddress(String address) {
        count("address:" + address, perAddress);
    }

    public void countAccount(String key) {
        count("account:" + key, perAccount);
    }

    public void clearAccount(String key) {
        counts.remove("account:" + key);
    }

    /** Counts first and checks after, so many requests at the same moment cannot slip through. */
    private void count(String key, int limit) {
        Instant now = clock.instant();
        Count count = counts.compute(key, (k, old) -> old == null || !now.isBefore(old.endsAt())
            ? new Count(now.plus(window), 1)
            : new Count(old.endsAt(), old.attempts() + 1));
        if (count.attempts() > limit) {
            throw new TooManyAttemptsException(Duration.between(now, count.endsAt()));
        }
    }

    @Scheduled(fixedDelayString = "PT1M")
    void removeOld() {
        Instant now = clock.instant();
        counts.values().removeIf(count -> !now.isBefore(count.endsAt()));
    }

    int size() {
        return counts.size();
    }
}
