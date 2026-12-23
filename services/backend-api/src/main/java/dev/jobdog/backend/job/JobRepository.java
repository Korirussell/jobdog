package dev.jobdog.backend.job;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JobRepository extends JpaRepository<JobEntity, UUID> {

    @Query("SELECT j FROM JobEntity j WHERE j.status = :status ORDER BY COALESCE(j.postedAt, j.createdAt) DESC")
    Page<JobEntity> findByStatusOrderByEffectiveDateDesc(
            @Param("status") JobStatus status,
            Pageable pageable
    );

    Page<JobEntity> findByStatus(JobStatus status, Pageable pageable);

    // CAST(... AS string) on every nullable String parameter that is used inside a
    // function call (LOWER, CONCAT) is required, not decorative: PostgreSQL's JDBC
    // driver cannot infer a type for an untyped NULL parameter, defaults it to
    // bytea, and then "function lower(bytea) does not exist" fails the whole
    // query — even for filter combinations that never touch that specific
    // parameter, because Postgres type-checks a prepared statement before any
    // predicate runs. This affected :company and :search before this change too;
    // it was only ever masked by every prior filtered request also setting
    // :location, which happened to be the one parameter Hibernate could type
    // correctly on its own.
    @Query("SELECT j FROM JobEntity j WHERE j.status = :status " +
           "AND (:location IS NULL OR LOWER(j.location) LIKE LOWER(CONCAT('%', CAST(:location AS string), '%'))) " +
           "AND (:remote IS NULL OR :remote = false OR LOWER(j.location) LIKE '%remote%') " +
           "AND (:company IS NULL OR LOWER(j.company) LIKE LOWER(CONCAT('%', CAST(:company AS string), '%'))) " +
           "AND (:search IS NULL OR (LOWER(j.title) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')) " +
           "     OR LOWER(j.company) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')))) " +
           "AND (:entryTypesActive = false OR j.entryType IN :entryTypes) " +
           // A job whose window doesn't include gradYear never matches — including
           // jobs with no window recorded at all (both bounds null), which is
           // correct: "graduating 2027" should not surface a posting with no known
           // eligibility window just because neither bound excludes it.
           "AND (:gradYear IS NULL OR (j.gradYearMin IS NOT NULL AND j.gradYearMax IS NOT NULL " +
           "     AND j.gradYearMin <= :gradYear AND j.gradYearMax >= :gradYear)) " +
           "AND (:companyTierActive = false OR LOWER(j.company) IN :companyTierCompanies) " +
           "AND (:hasSalary IS NULL OR :hasSalary = false OR j.salaryRaw IS NOT NULL) " +
           "AND (:rolesActive = false OR j.roleCategory IN :roles) " +
           "AND (:usOnly = false OR j.locationScope = 'US_OR_REMOTE') " +
           "AND (:hideNoSponsorship = false OR j.facts.noSponsorship = false) " +
           "AND (:hideCitizenshipRequired = false OR j.facts.citizenshipRequired = false) " +
           "AND (:hideClearanceRequired = false OR j.facts.clearanceRequired = false) " +
           "AND (:hideAdvancedDegree = false OR j.facts.advancedDegree = false) " +
           "AND j.createdAt > :addedAfter " +
           "AND (:minPayActive = false OR (j.facts.payCurrency = 'USD' AND j.facts.payAnnualMin >= :minAnnualPay)) " +
           // A cohort-gated posting whose window has already fully passed (e.g.
           // "New Grad 2025" sitting unfiltered in an August 2026 feed) is only
           // still ACTIVE because the company never took it down — it's not a
           // real option for anyone browsing today. Only applies when the caller
           // didn't ask for a specific year; an explicit gradYear=2025 search
           // should still be able to find it.
           "AND (:gradYear IS NOT NULL OR j.entryType != 'NEW_GRAD_COHORT' " +
           "     OR j.gradYearMax IS NULL OR j.gradYearMax >= :currentYear) " +
           // A flat 1,000+-row feed sorted purely by recency buries the roles
           // that actually match what someone came here for underneath whatever
           // happened to get scraped most recently. Cohort-gated new-grad roles
           // (the precise match) surface before the broader open-entry-level
           // bucket, before everything else; recency is only the tiebreaker
           // within each group now, not the primary sort.
           "ORDER BY (CASE WHEN j.entryType = 'NEW_GRAD_COHORT' THEN 0 " +
           "               WHEN j.entryType = 'ENTRY_LEVEL_OPEN' THEN 1 " +
           "               WHEN j.entryType = 'INTERN' THEN 0 " +
           "               ELSE 2 END), " +
           "         COALESCE(j.postedAt, j.createdAt) DESC, j.id")
    Page<JobEntity> findByFilters(
            @Param("status") JobStatus status,
            @Param("location") String location,
            @Param("remote") Boolean remote,
            @Param("company") String company,
            @Param("search") String search,
            @Param("entryTypesActive") boolean entryTypesActive,
            @Param("entryTypes") Collection<String> entryTypes,
            @Param("gradYear") Integer gradYear,
            @Param("companyTierActive") boolean companyTierActive,
            @Param("companyTierCompanies") Collection<String> companyTierCompanies,
            @Param("hasSalary") Boolean hasSalary,
            @Param("rolesActive") boolean rolesActive,
            @Param("roles") Collection<String> roles,
            @Param("usOnly") boolean usOnly,
            @Param("hideNoSponsorship") boolean hideNoSponsorship,
            @Param("hideCitizenshipRequired") boolean hideCitizenshipRequired,
            @Param("hideClearanceRequired") boolean hideClearanceRequired,
            @Param("hideAdvancedDegree") boolean hideAdvancedDegree,
            @Param("addedAfter") Instant addedAfter,
            @Param("minPayActive") boolean minPayActive,
            @Param("minAnnualPay") BigDecimal minAnnualPay,
            @Param("currentYear") int currentYear,
            Pageable pageable
    );

    @Query("SELECT j.id AS jobId, j.postedAt AS postedAt, j.createdAt AS addedAt FROM JobEntity j "
            + "WHERE j.status = dev.jobdog.backend.job.JobStatus.ACTIVE ORDER BY j.id")
    List<OpenJob> findOpenJobs();

    interface OpenJob {
        UUID getJobId();

        Instant getPostedAt();

        Instant getAddedAt();
    }

    Optional<JobEntity> findByIdAndStatus(UUID id, JobStatus status);

    Optional<JobEntity> findBySourceUrl(String sourceUrl);

    @Query("SELECT j FROM JobEntity j WHERE LOWER(j.company) = LOWER(:company)")
    List<JobEntity> findByCompanyIgnoreCase(@Param("company") String company);

    @Query("SELECT MAX(COALESCE(j.postedAt, j.scrapedAt)) FROM JobEntity j WHERE j.status = dev.jobdog.backend.job.JobStatus.ACTIVE")
    java.time.Instant findLatestEffectiveDateForActiveJobs();
}
