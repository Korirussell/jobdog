package dev.jobdog.backend.auth;

import java.time.Instant;
import java.util.UUID;

public record AuthResponse(
        Status status,
        UUID userId,
        String email,
        String displayName,
        String token,
        Instant expiresAt
) {

    public enum Status {
        SIGNED_IN,
        CHECK_EMAIL
    }

    public static AuthResponse checkEmail() {
        return new AuthResponse(Status.CHECK_EMAIL, null, null, null, null, null);
    }
}
