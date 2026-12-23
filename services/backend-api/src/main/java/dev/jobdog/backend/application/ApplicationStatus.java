package dev.jobdog.backend.application;

import java.util.Locale;
import java.util.Set;

public enum ApplicationStatus {
    OPENED,
    APPLIED,
    SCORED,
    INTERVIEWING,
    OFFER,
    REJECTED,
    WITHDRAWN,
    FAILED;

    private static final Set<ApplicationStatus> CHOICES = Set.of(OPENED, APPLIED, INTERVIEWING, OFFER, REJECTED, WITHDRAWN);

    public static ApplicationStatus choice(String value) {
        for (ApplicationStatus status : CHOICES) {
            if (value != null && status.name().equals(value.trim().toUpperCase(Locale.ROOT))) {
                return status;
            }
        }
        throw new IllegalArgumentException("Invalid status: " + value);
    }

    public ApplicationStatus shown() {
        return this == SCORED ? APPLIED : this;
    }

    public boolean isSubmitted() {
        return this != OPENED;
    }

    public boolean meansInterview() {
        return this == INTERVIEWING || this == OFFER;
    }
}
