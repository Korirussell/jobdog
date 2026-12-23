package dev.jobdog.backend.application;

import com.theokanning.openai.service.OpenAiService;
import dev.jobdog.backend.resume.StorageService;
import dev.jobdog.backend.support.IntegrationTest;
import dev.jobdog.backend.support.TestAccounts;
import dev.jobdog.backend.support.TestAccounts.Account;
import dev.jobdog.backend.support.TestJobs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class ApplicationTrackingIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @MockBean private StorageService storage;
    @MockBean private OpenAiService openAi;

    private Account account;
    private UUID job;

    @BeforeEach
    void setUp() throws Exception {
        account = TestAccounts.register(mvc);
        job = TestJobs.insert(jdbc, "Acme", "Software Engineer Intern", Map.of());
    }

    @Test
    void openingAJobNeedsNoResumeAndIsNotAnApplicationYet() throws Exception {
        open(job).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("OPENED"));
        open(job).andExpect(status().isOk());
        list().andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].submitted").value(false))
                .andExpect(jsonPath("$[0].resumeId").value(nullValue()))
                .andExpect(jsonPath("$[0].history[*].status", contains("OPENED")));
    }

    @Test
    void onlyAYesMakesItApplied() throws Exception {
        setStatus(idOf(open(job)), "APPLIED").andExpect(jsonPath("$.submitted").value(true));
        open(job).andExpect(jsonPath("$.status").value("APPLIED"));
        list().andExpect(jsonPath("$[0].history[*].status", contains("OPENED", "APPLIED")));
    }

    @Test
    void theOldApplyRequestStillWorksWithAndWithoutAnEarlierOpen() throws Exception {
        open(job);
        send(post("/api/v1/jobs/" + job + "/applications"), "{}").andExpect(jsonPath("$.status").value("APPLIED"));
        UUID another = TestJobs.insert(jdbc, "Acme", "Data Intern", Map.of());
        send(post("/api/v1/jobs/" + another + "/applications"), "{}").andExpect(jsonPath("$.status").value("APPLIED"));
    }

    @Test
    void aRejectionAfterAnInterviewStillCountsAsAnInterview() throws Exception {
        String id = idOf(open(job));
        setStatus(id, "APPLIED");
        setStatus(id, "INTERVIEWING");
        setStatus(id, "REJECTED").andExpect(jsonPath("$.reachedInterview").value(true));
    }

    @Test
    void aMistakeCorrectedStraightAwayLeavesNoTrace() throws Exception {
        String id = idOf(open(job));
        setStatus(id, "APPLIED");
        setStatus(id, "OFFER");
        setStatus(id, "APPLIED").andExpect(jsonPath("$.reachedInterview").value(false))
                .andExpect(jsonPath("$.history[*].status", contains("OPENED", "APPLIED")));
    }

    @Test
    void jobsFromOtherSitesCanBeAddedAndDeleted() throws Exception {
        String id = idOf(send(post("/api/v1/applications"), """
                {"jobTitle":"Platform Intern","company":"Contoso","jobUrl":"https://contoso.example/jobs/1",
                 "status":"INTERVIEWING","appliedOn":"2026-09-01","notes":"Referred by Sam"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobId").value(nullValue()))
                .andExpect(jsonPath("$.appliedAt").value("2026-09-01T12:00:00Z"))
                .andExpect(jsonPath("$.history[*].status", contains("APPLIED", "INTERVIEWING"))));
        mvc.perform(delete("/api/v1/applications/" + id).header("Origin", TestAccounts.ORIGIN).cookie(account.session()))
                .andExpect(status().isNoContent());
        list().andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void unsafeLinksAndImpossibleDatesAreRefused() throws Exception {
        send(post("/api/v1/applications"), "{\"jobTitle\":\"a\",\"company\":\"b\",\"jobUrl\":\"javascript:alert(1)\"}")
                .andExpect(status().isBadRequest());
        send(post("/api/v1/applications"), "{\"jobTitle\":\"a\",\"company\":\"b\",\"appliedOn\":\"2099-01-01\"}")
                .andExpect(status().isBadRequest());
        send(post("/api/v1/applications"), "{\"jobTitle\":\" \",\"company\":\"b\"}").andExpect(status().isBadRequest());
    }

    @Test
    void nobodyElseCanChangeOrDeleteAnApplication() throws Exception {
        String id = idOf(open(job));
        account = TestAccounts.register(mvc);
        setStatus(id, "OFFER").andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/applications/" + id).header("Origin", TestAccounts.ORIGIN).cookie(account.session()))
                .andExpect(status().isNotFound());
    }

    @Test
    void aClosedJobStaysVisibleAndSaysItIsClosed() throws Exception {
        send(post("/api/v1/saved-jobs"), "{\"jobId\":\"" + job + "\"}").andExpect(status().isOk());
        open(job);
        jdbc.update("UPDATE jobs SET status = 'CLOSED' WHERE id = ?", job);

        mvc.perform(get("/api/v1/saved-jobs").cookie(account.session())).andExpect(jsonPath("$.items[0].jobStatus").value("CLOSED"));
        list().andExpect(jsonPath("$[0].jobStatus").value("CLOSED"));
        mvc.perform(get("/api/v1/jobs/" + job)).andExpect(status().isOk()).andExpect(jsonPath("$.jobStatus").value("CLOSED"));
    }

    @Test
    void aMergedJobKeepsTheEarlierApplication() throws Exception {
        String id = idOf(open(job));
        setStatus(id, "APPLIED");
        UUID kept = TestJobs.insert(jdbc, "Acme", "Software Engineer Intern", Map.of());
        jdbc.update("UPDATE jobs SET status = 'CLOSED', merged_into = ? WHERE id = ?", kept, job);

        open(kept).andExpect(jsonPath("$.applicationId").value(id)).andExpect(jsonPath("$.status").value("APPLIED"));
        list().andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].currentJobId").value(kept.toString()))
                .andExpect(jsonPath("$[0].jobStatus").value("ACTIVE"));
    }

    private ResultActions open(UUID jobId) throws Exception {
        return send(post("/api/v1/jobs/" + jobId + "/applications/opened"), "");
    }

    private ResultActions setStatus(String id, String value) throws Exception {
        return send(patch("/api/v1/applications/" + id + "/status"), "{\"status\":\"" + value + "\"}");
    }

    private ResultActions list() throws Exception {
        return mvc.perform(get("/api/v1/applications").cookie(account.session())).andExpect(status().isOk());
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request.header("Origin", TestAccounts.ORIGIN).cookie(account.session())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String idOf(ResultActions response) throws Exception {
        return com.jayway.jsonpath.JsonPath.read(response.andReturn().getResponse().getContentAsString(), "$.applicationId");
    }
}
