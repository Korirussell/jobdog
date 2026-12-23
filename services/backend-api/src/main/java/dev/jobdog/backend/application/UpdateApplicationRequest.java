package dev.jobdog.backend.application;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record UpdateApplicationRequest(
        String status,
        LocalDate deadline,
        @Size(max = 5000) String notes,
        boolean clearDeadline,
        boolean clearNotes,
        UUID resumeId,
        boolean clearResume
) {
}
