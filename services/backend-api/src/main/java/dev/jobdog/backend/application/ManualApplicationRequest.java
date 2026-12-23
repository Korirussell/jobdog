package dev.jobdog.backend.application;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record ManualApplicationRequest(
        @NotBlank @Size(max = 255) String jobTitle,
        @NotBlank @Size(max = 255) String company,
        @Size(max = 2048) String jobUrl,
        String status,
        LocalDate appliedOn,
        UUID resumeId,
        @Size(max = 5000) String notes
) {
}
