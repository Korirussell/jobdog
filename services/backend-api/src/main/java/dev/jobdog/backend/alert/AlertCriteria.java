package dev.jobdog.backend.alert;

import com.fasterxml.jackson.annotation.JsonInclude;
import dev.jobdog.backend.job.JobFilterRequest;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AlertCriteria(
        @NotEmpty @Size(max = 3) List<@Pattern(regexp = "INTERN|NEW_GRAD_COHORT|ENTRY_LEVEL_OPEN") String> entryTypes,
        @NotEmpty @Size(max = 10) List<@Pattern(regexp = "[A-Z_]{2,24}") String> roles,
        @Size(max = 100) String search,
        @Size(max = 100) String location,
        @Pattern(regexp = "ANY|FAANG|UNICORN|NOTABLE") String companyTier,
        @Min(2020) @Max(2100) Integer gradYear,
        @Min(0) @Max(9_999_999) Integer minAnnualPay,
        boolean remote,
        boolean hasSalary,
        boolean includeOutsideUs,
        boolean hideNoSponsorship,
        boolean hideCitizenshipRequired,
        boolean hideClearanceRequired,
        boolean hideAdvancedDegree
) {

    JobFilterRequest toFilter(int page, int size) {
        return new JobFilterRequest(page, size, location, remote, null, search, entryTypes, gradYear, companyTier, hasSalary, null,
                String.join(",", roles), includeOutsideUs, hideNoSponsorship, hideCitizenshipRequired, hideClearanceRequired,
                hideAdvancedDegree, minAnnualPay);
    }
}
