package dev.jobdog.backend.job;

import com.theokanning.openai.service.OpenAiService;
import dev.jobdog.backend.resume.StorageService;
import dev.jobdog.backend.support.IntegrationTest;
import dev.jobdog.backend.support.TestJobs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class JobListingIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @MockBean private StorageService storage;
    @MockBean private OpenAiService openAi;

    private String company;

    @BeforeEach
    void useACompanyOfItsOwn() {
        company = "Co" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    void rolesAndRegionAreChosenSeparately() throws Exception {
        job("Software", Map.of("role_category", "SOFTWARE"));
        job("Data", Map.of("role_category", "DATA_ML"));
        job("Hardware", Map.of("role_category", "HARDWARE"));
        job("Abroad", Map.of("role_category", "SOFTWARE", "location_scope", "NON_US"));

        expectTitles(list(), "Software", "Data");
        expectTitles(list("roles", "SOFTWARE"), "Software");
        expectTitles(list("roles", "SOFTWARE,HARDWARE"), "Software", "Hardware");
        expectTitles(list("roles", "SOFTWARE", "includeOutsideUs", "true"), "Software", "Abroad");
        expectTitles(list("roles", "ALL"), "Software", "Data", "Hardware");
        expectTitles(list("sweOnly", "false"), "Software", "Data", "Hardware", "Abroad");
    }

    @Test
    void eligibilityFiltersHideOnlyJobsThatSayso() throws Exception {
        job("Open", Map.of());
        job("NoVisa", Map.of("no_sponsorship", true));
        job("Citizens", Map.of("citizenship_required", true));
        job("Cleared", Map.of("clearance_required", true));
        job("Masters", Map.of("advanced_degree", true));

        expectTitles(list("hideNoSponsorship", "true"), "Open", "Citizens", "Cleared", "Masters");
        expectTitles(list("hideCitizenshipRequired", "true"), "Open", "NoVisa", "Cleared", "Masters");
        expectTitles(list("hideClearanceRequired", "true", "hideAdvancedDegree", "true"), "Open", "NoVisa", "Citizens");
    }

    @Test
    void minimumPayComparesHourlyAndYearlyJobs() throws Exception {
        job("Hourly", pay("45", "HOUR", "93600", "USD"));
        job("Yearly", pay("90000", "YEAR", "90000", "USD"));
        job("Pounds", pay("95000", "YEAR", "95000", "GBP"));
        job("Unstated", Map.of());

        expectTitles(list("minAnnualPay", "93000"), "Hourly");
        expectTitles(list("minAnnualPay", "80000"), "Hourly", "Yearly");
        expectTitles(list(), "Hourly", "Yearly", "Pounds", "Unstated");
    }

    @Test
    void theJobPageShowsTheSentenceBehindEachRequirement() throws Exception {
        UUID id = job("NoVisa", Map.of("no_sponsorship", true));
        jdbc.update("UPDATE jobs SET eligibility_evidence = ?::jsonb WHERE id = ?",
                "{\"no_sponsorship\":\"We cannot sponsor visas.\"}", id);

        mvc.perform(get("/api/v1/jobs/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligibility.noSponsorship").value(true))
                .andExpect(jsonPath("$.eligibility.citizenshipRequired").value(false))
                .andExpect(jsonPath("$.eligibility.evidence.no_sponsorship").value("We cannot sponsor visas."))
                .andExpect(jsonPath("$.pay").value(nullValue()));
    }

    @Test
    void aLinkToAMergedJobOpensTheOneThatWasKept() throws Exception {
        UUID kept = job("Kept", Map.of());
        UUID duplicate = job("Duplicate", Map.of("status", "CLOSED", "merged_into", kept));

        mvc.perform(get("/api/v1/jobs/" + duplicate))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobId").value(kept.toString()));
    }

    private UUID job(String title, Map<String, Object> columns) {
        return TestJobs.insert(jdbc, company, title, columns);
    }

    private static Map<String, Object> pay(String min, String period, String annual, String currency) {
        return Map.of("pay_min", new BigDecimal(min), "pay_max", new BigDecimal(min), "pay_period", period,
                "pay_annual_min", new BigDecimal(annual), "pay_currency", currency);
    }

    private ResultActions list(String... parameters) throws Exception {
        MockHttpServletRequestBuilder request = get("/api/v1/jobs").param("company", company).param("size", "50");
        for (int i = 0; i < parameters.length; i += 2) {
            request.param(parameters[i], parameters[i + 1]);
        }
        return mvc.perform(request).andExpect(status().isOk());
    }

    private static void expectTitles(ResultActions response, String... titles) throws Exception {
        response.andExpect(jsonPath("$.items[*].title", containsInAnyOrder(titles)));
    }
}
