package dev.jobdog.backend.application;

import dev.jobdog.backend.job.JobEntity;
import dev.jobdog.backend.resume.ResumeEntity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ApplicationView(
        UUID applicationId,
        UUID jobId,
        UUID currentJobId,
        String jobTitle,
        String company,
        String jobUrl,
        String jobStatus,
        String status,
        boolean submitted,
        boolean reachedInterview,
        Instant openedAt,
        Instant appliedAt,
        UUID resumeId,
        String resumeName,
        LocalDate deadline,
        String notes,
        List<Change> history
) {

    public record Change(String status, Instant changedAt) {
    }

    static ApplicationView of(ApplicationEntity application, JobEntity job, List<ApplicationEventEntity> events) {
        ResumeEntity resume = application.getResume();
        ApplicationStatus status = application.getStatus().shown();
        return new ApplicationView(
                application.getId(),
                application.getJob() == null ? null : application.getJob().getId(),
                job == null ? null : job.getId(),
                job == null ? application.getJobTitle() : job.getTitle(),
                job == null ? application.getCompany() : job.getCompany(),
                job == null ? application.getJobUrl() : job.getSourceUrl(),
                job == null ? null : job.getStatus().name(),
                status.name(),
                status.isSubmitted(),
                status.isSubmitted() && (status.meansInterview() || events.stream().anyMatch(event -> event.getStatus().meansInterview())),
                application.getOpenedAt(),
                application.getAppliedAt() == null ? application.getOpenedAt() : application.getAppliedAt(),
                resume == null ? null : resume.getId(),
                resume == null ? null : nameOf(resume),
                application.getDeadline(),
                application.getNotes(),
                events.stream().map(event -> new Change(event.getStatus().shown().name(), event.getChangedAt())).toList());
    }

    private static String nameOf(ResumeEntity resume) {
        String label = resume.getLabel();
        return label == null || label.isBlank() || "default".equals(label) ? resume.getOriginalFilename() : label;
    }
}
