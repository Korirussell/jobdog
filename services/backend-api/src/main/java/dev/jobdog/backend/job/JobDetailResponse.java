package dev.jobdog.backend.job;

import java.time.Instant;
import java.util.UUID;

public record JobDetailResponse(
        UUID jobId,
        String title,
        String company,
        String location,
        String employmentType,
        Instant postedAt,
        Instant scrapedAt,
        String jobStatus,
        String applyUrl,
        String description,
        String companyTier,
        String experienceLevel,
        String entryType,
        Integer gradYearMin,
        Integer gradYearMax,
        String gradEvidence,
        String salaryRaw,
        String roleCategory,
        PostingFacts.Eligibility eligibility,
        PostingFacts.Pay pay
) {
}
