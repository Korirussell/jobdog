package dev.jobdog.backend.ratelimit;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RateLimiterTest {

    private final RateLimiter limiter = new RateLimiter();
    private final RateLimit twice = new RateLimit("test", 2, Duration.ofHours(1), "Slow down");

    @Test
    void refusesOnceTheAllowanceIsSpent() {
        limiter.require(twice, "a");
        limiter.require(twice, "A ");
        assertThrows(TooManyRequestsException.class, () -> limiter.require(twice, "a"));
    }

    @Test
    void countsEachKeyAndLimitSeparately() {
        limiter.require(twice, "a");
        limiter.require(twice, "a");
        assertDoesNotThrow(() -> limiter.require(twice, "b"));
        assertDoesNotThrow(() -> limiter.require(new RateLimit("other", 1, Duration.ofHours(1), ""), "a"));
    }
}
