package dev.jobdog.backend.application;

import dev.jobdog.backend.job.JobEntity;
import dev.jobdog.backend.job.JobRepository;
import dev.jobdog.backend.job.MergedJobs;
import dev.jobdog.backend.resume.ResumeEntity;
import dev.jobdog.backend.resume.ResumeRepository;
import dev.jobdog.backend.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ApplicationService {

    private final ApplicationRepository applications;
    private final ApplicationEventRepository events;
    private final ApplicationHistory history;
    private final UserRepository users;
    private final ResumeRepository resumes;
    private final JobRepository jobs;
    private final MergedJobs mergedJobs;

    public ApplicationService(ApplicationRepository applications,
                              ApplicationEventRepository events,
                              ApplicationHistory history,
                              UserRepository users,
                              ResumeRepository resumes,
                              JobRepository jobs,
                              MergedJobs mergedJobs) {
        this.applications = applications;
        this.events = events;
        this.history = history;
        this.users = users;
        this.resumes = resumes;
        this.jobs = jobs;
        this.mergedJobs = mergedJobs;
    }

    @Transactional(readOnly = true)
    public List<ApplicationView> list(UUID userId) {
        List<ApplicationEntity> found = applications.findByUserNewestFirst(userId);
        Map<UUID, List<ApplicationEventEntity>> eventsByApplication = events
                .findByApplication_IdInOrderByChangedAtAscCreatedAtAsc(found.stream().map(ApplicationEntity::getId).toList())
                .stream().collect(Collectors.groupingBy(event -> event.getApplication().getId()));
        Function<JobEntity, JobEntity> currentVersion = mergedJobs.currentVersions(
                found.stream().map(ApplicationEntity::getJob).filter(Objects::nonNull).toList());

        return found.stream().map(application -> ApplicationView.of(
                application,
                application.getJob() == null ? null : currentVersion.apply(application.getJob()),
                eventsByApplication.getOrDefault(application.getId(), List.of()))).toList();
    }

    @Transactional
    public ApplicationView open(UUID userId, UUID jobId) {
        ApplicationEntity application = forJob(userId, jobId);
        application.setOpenedAt(Instant.now());
        return view(application);
    }

    @Transactional
    public ApplicationView apply(UUID userId, UUID jobId, UUID resumeId) {
        ApplicationEntity application = forJob(userId, jobId);
        if (resumeId != null) {
            application.setResume(ownedResume(userId, resumeId));
        }
        if (application.getStatus() == ApplicationStatus.OPENED) {
            changeStatus(application, ApplicationStatus.APPLIED);
        }
        return view(application);
    }

    @Transactional
    public ApplicationView addManually(UUID userId, ManualApplicationRequest request) {
        ApplicationStatus status = request.status() == null ? ApplicationStatus.APPLIED : ApplicationStatus.choice(request.status());
        ApplicationEntity application = new ApplicationEntity();
        application.setUser(users.getReferenceById(userId));
        application.setJobTitle(request.jobTitle().trim());
        application.setCompany(request.company().trim());
        application.setJobUrl(webAddress(request.jobUrl()));
        application.setNotes(blankToNull(request.notes()));
        application.setStatus(status);
        application.setOpenedAt(Instant.now());
        application.setAppliedAt(status.isSubmitted() ? startOf(request.appliedOn()) : null);
        if (request.resumeId() != null) {
            application.setResume(ownedResume(userId, request.resumeId()));
        }
        applications.saveAndFlush(application);
        if (status.isSubmitted()) {
            history.record(application, ApplicationStatus.APPLIED, application.getAppliedAt());
        }
        if (status != ApplicationStatus.APPLIED) {
            history.record(application, status, Instant.now());
        }
        return view(application);
    }

    @Transactional
    public ApplicationView update(UUID applicationId, UUID userId, UpdateApplicationRequest request) {
        ApplicationEntity application = owned(applicationId, userId);
        if (request.status() != null && !request.status().isBlank()) {
            changeStatus(application, ApplicationStatus.choice(request.status()));
        }
        if (request.clearDeadline() || request.deadline() != null) {
            application.setDeadline(request.clearDeadline() ? null : request.deadline());
        }
        if (request.clearNotes() || request.notes() != null) {
            application.setNotes(request.clearNotes() ? null : blankToNull(request.notes()));
        }
        if (request.clearResume() || request.resumeId() != null) {
            application.setResume(request.clearResume() ? null : ownedResume(userId, request.resumeId()));
        }
        return view(application);
    }

    @Transactional
    public void delete(UUID applicationId, UUID userId) {
        applications.deleteWithScores(owned(applicationId, userId).getId());
    }

    private ApplicationEntity forJob(UUID userId, UUID jobId) {
        JobEntity job = jobs.findById(jobId).map(mergedJobs::currentVersion)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found"));
        return applications.findForJob(userId, job.getId()).stream().findFirst().orElseGet(() -> {
            applications.insertOpened(UUID.randomUUID(), userId, job.getId());
            ApplicationEntity application = applications.findForJob(userId, job.getId()).getFirst();
            history.record(application, ApplicationStatus.OPENED, Instant.now());
            return application;
        });
    }

    private void changeStatus(ApplicationEntity application, ApplicationStatus status) {
        Instant now = Instant.now();
        if (status.isSubmitted() && application.getAppliedAt() == null) {
            application.setAppliedAt(now);
        }
        if (!status.isSubmitted()) {
            application.setAppliedAt(null);
        }
        application.setStatus(status);
        history.record(application, status, now);
    }

    private ApplicationView view(ApplicationEntity application) {
        applications.flush();
        return ApplicationView.of(application,
                application.getJob() == null ? null : mergedJobs.currentVersion(application.getJob()),
                events.findByApplication_IdInOrderByChangedAtAscCreatedAtAsc(List.of(application.getId())));
    }

    private ApplicationEntity owned(UUID applicationId, UUID userId) {
        return applications.findByIdAndUser_Id(applicationId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));
    }

    private ResumeEntity ownedResume(UUID userId, UUID resumeId) {
        return resumes.findOwned(resumeId, userId).orElseThrow(() -> new IllegalArgumentException("Resume not found"));
    }

    private static Instant startOf(LocalDate day) {
        if (day == null) {
            return Instant.now();
        }
        if (day.isAfter(LocalDate.now(ZoneOffset.UTC).plusDays(1))) {
            throw new IllegalArgumentException("The date you applied cannot be in the future.");
        }
        Instant noon = day.atTime(12, 0).toInstant(ZoneOffset.UTC);
        return noon.isBefore(Instant.now()) ? noon : Instant.now();
    }

    private static String webAddress(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            URI address = URI.create(value.trim());
            if (address.getHost() != null && ("https".equalsIgnoreCase(address.getScheme()) || "http".equalsIgnoreCase(address.getScheme()))) {
                return address.toString();
            }
        } catch (IllegalArgumentException malformed) {
            throw new IllegalArgumentException("Enter a full link that starts with https://", malformed);
        }
        throw new IllegalArgumentException("Enter a full link that starts with https://");
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
