package dev.jobdog.backend.ratelimit;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.limits")
public record RateLimits(
        @DefaultValue("30") int authRequestsPerMinute,
        @DefaultValue("5") int signInAttemptsPerMinute,
        @DefaultValue("5") int emailsPerHour,
        @DefaultValue("10") int uploadsPerHour,
        @DefaultValue("10") int analysesPerDay,
        @DefaultValue("60") int reportsPerHour,
        @DefaultValue("120") int usageCountsPerHour
) {

    private static final String SLOW_DOWN = "Too many attempts. Wait a minute and try again.";

    public RateLimit authPerAddress() {
        return new RateLimit("auth", authRequestsPerMinute, Duration.ofMinutes(1), SLOW_DOWN);
    }

    public RateLimit signInPerAccount() {
        return new RateLimit("sign-in", signInAttemptsPerMinute, Duration.ofMinutes(1), SLOW_DOWN);
    }

    public RateLimit emailsPerRecipient() {
        return new RateLimit("emails", emailsPerHour, Duration.ofHours(1),
                "Too many emails requested. Try again in an hour.");
    }

    public RateLimit uploads() {
        return new RateLimit("uploads", uploadsPerHour, Duration.ofHours(1),
                "Too many uploads. Try again in an hour.");
    }

    public RateLimit analyses() {
        return new RateLimit("analyses", analysesPerDay, Duration.ofDays(1),
                "You have reached today's limit of " + analysesPerDay + " analyses. Try again tomorrow.");
    }

    public RateLimit usageCounts() {
        return new RateLimit("usage", usageCountsPerHour, Duration.ofHours(1), SLOW_DOWN);
    }

    public RateLimit reports() {
        return new RateLimit("reports", reportsPerHour, Duration.ofHours(1),
                "Too many link reports. Try again in an hour.");
    }
}
