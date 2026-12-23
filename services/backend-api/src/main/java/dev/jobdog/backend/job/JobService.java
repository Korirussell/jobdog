package dev.jobdog.backend.job;

import dev.jobdog.backend.matching.LocalMatchingService;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.math.BigDecimal;
import java.time.Year;
import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service layer for job listing and retrieval operations.
 * Implements business logic for job filtering, pagination, and personalized matching.
 * Demonstrates Service Layer pattern and Dependency Injection.
 */
@Service
public class JobService {

    private final JobRepository jobRepository;
    private final LocalMatchingService localMatchingService;
    private final MergedJobs mergedJobs;

    /**
     * Constructor injection of dependencies (IoC principle).
     * @param jobRepository Data access layer for job entities
     * @param localMatchingService Deterministic matching algorithm for user-job fit
     */
    public JobService(JobRepository jobRepository, LocalMatchingService localMatchingService, MergedJobs mergedJobs) {
        this.jobRepository = jobRepository;
        this.localMatchingService = localMatchingService;
        this.mergedJobs = mergedJobs;
    }

    /**
     * Retrieves paginated job listings with optional filtering.
     * For authenticated users, calculates match percentage based on resume profile.
     * Uses read-only transaction for performance optimization.
     * 
     * @param filter Pagination and filter criteria
     * @param userId Optional user ID for personalized matching (null for anonymous)
     * @return Paginated job list with match scores and metadata
     */
    @Transactional(readOnly = true)
    public JobListResponse listActiveJobs(JobFilterRequest filter, UUID userId) {
        Page<JobEntity> jobPage = findOpenJobs(filter, Instant.EPOCH);

        List<JobSummaryResponse> items = jobPage.getContent()
                .stream()
                .map(job -> {
                    // Calculate local match percentage if user is authenticated
                    Integer matchPercentage = null;
                    if (userId != null) {
                        try {
                            matchPercentage = localMatchingService.calculateUserJobMatch(
                                userId,
                                job.getDescriptionText()
                            );
                        } catch (Exception e) {
                            // If matching fails, just return null - don't break the feed
                        }
                    }

                    String companyTier = CompanyTier.lookup(job.getCompany());

                    return new JobSummaryResponse(
                            job.getId(),
                            job.getTitle(),
                            job.getCompany(),
                            job.getLocation(),
                            job.getEmploymentType(),
                            job.getPostedAt(),
                            job.getScrapedAt(),
                            job.getCreatedAt(),
                            job.getStatus().name(),
                            job.getSourceUrl(),
                            matchPercentage,
                            companyTier,
                            job.getExperienceLevel(),
                            job.getEntryType(),
                            job.getGradYearMin() == null ? null : job.getGradYearMin().intValue(),
                            job.getGradYearMax() == null ? null : job.getGradYearMax().intValue(),
                            job.getSalaryRaw(),
                            job.getRoleCategory(),
                            job.getFacts().eligibility(),
                            job.getFacts().pay()
                    );
                })
                .toList();

        Instant lastSync = jobRepository.findLatestEffectiveDateForActiveJobs();

        return new JobListResponse(items, filter.page(), filter.size(), jobPage.getTotalElements(), lastSync);
    }

    /**
     * Retrieves full details for a specific active job.
     * 
     * @param jobId Unique identifier for the job
     * @return Complete job details including full description
     * @throws ResponseStatusException 404 if job not found or inactive
     */
    @Transactional(readOnly = true)
    public JobDetailResponse getActiveJob(UUID jobId) {
        JobEntity job = jobRepository.findById(jobId)
                .map(mergedJobs::currentVersion)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found"));

        return new JobDetailResponse(
                job.getId(),
                job.getTitle(),
                job.getCompany(),
                job.getLocation(),
                job.getEmploymentType(),
                job.getPostedAt(),
                job.getScrapedAt(),
                job.getStatus().name(),
                job.getSourceUrl(),
                job.getDescriptionText(),
                CompanyTier.lookup(job.getCompany()),
                job.getExperienceLevel(),
                job.getEntryType(),
                job.getGradYearMin() == null ? null : job.getGradYearMin().intValue(),
                job.getGradYearMax() == null ? null : job.getGradYearMax().intValue(),
                job.getGradEvidence(),
                job.getSalaryRaw(),
                job.getRoleCategory(),
                job.getFacts().eligibility(),
                job.getFacts().pay()
        );
    }

    public List<JobRepository.OpenJob> listOpenJobs() {
        return jobRepository.findOpenJobs();
    }

    @Transactional(readOnly = true)
    public Page<JobEntity> findOpenJobs(JobFilterRequest filter, Instant addedAfter) {
        // Pageable without sort — ordering is handled by COALESCE in the JPQL queries
        Pageable pageable = PageRequest.of(filter.page(), filter.size());

        List<String> roles = JobRoles.resolve(filter.roles(), filter.sweOnly());
        boolean rolesActive = !roles.isEmpty();
        boolean usOnly = !filter.includeOutsideUs() && !Boolean.FALSE.equals(filter.sweOnly());
        boolean minPayActive = filter.minAnnualPay() != null && filter.minAnnualPay() > 0;

        boolean companyTierActive = filter.companyTier() != null;
        Set<String> companyTierCompanies = companyTierActive
                ? CompanyTier.companiesForTier(filter.companyTier())
                // Hibernate needs a non-empty collection to bind an IN clause; the
                // filter is inactive here so its contents are never evaluated.
                : Set.of("__none__");

        boolean entryTypesActive = filter.entryTypes() != null && !filter.entryTypes().isEmpty();
        List<String> entryTypes = entryTypesActive ? filter.entryTypes() : List.of("__none__");

        return jobRepository.findByFilters(
                JobStatus.ACTIVE,
                filter.location(),
                filter.remote(),
                filter.company(),
                filter.search(),
                entryTypesActive,
                entryTypes,
                filter.gradYear(),
                companyTierActive,
                companyTierCompanies,
                filter.hasSalary(),
                rolesActive,
                rolesActive ? roles : List.of("__none__"),
                usOnly,
                filter.hideNoSponsorship(),
                filter.hideCitizenshipRequired(),
                filter.hideClearanceRequired(),
                filter.hideAdvancedDegree(),
                addedAfter,
                minPayActive,
                minPayActive ? BigDecimal.valueOf(filter.minAnnualPay()) : BigDecimal.ZERO,
                Year.now().getValue(),
                pageable
        );
    }
}
