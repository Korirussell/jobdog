package dev.jobdog.backend.ratelimit;

import java.time.Duration;

public record RateLimit(String name, int capacity, Duration window, String message) {
}
