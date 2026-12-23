package dev.jobdog.backend.auth.session;

import java.time.Instant;

public record IssuedSession(String token, Instant expiresAt) {
}
