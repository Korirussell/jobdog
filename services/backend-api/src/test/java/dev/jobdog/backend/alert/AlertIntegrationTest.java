package dev.jobdog.backend.alert;

import com.theokanning.openai.service.OpenAiService;
import dev.jobdog.backend.mail.MailMessage;
import dev.jobdog.backend.mail.Mailer;
import dev.jobdog.backend.resume.StorageService;
import dev.jobdog.backend.support.IntegrationTest;
import dev.jobdog.backend.support.TestAccounts;
import dev.jobdog.backend.support.TestAccounts.Account;
import dev.jobdog.backend.support.TestJobs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class AlertIntegrationTest {

    private static final Instant TODAY = Instant.now().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.DAYS).plus(14, ChronoUnit.HOURS);

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private DigestSchedule schedule;
    @MockBean private StorageService storage;
    @MockBean private OpenAiService openAi;
    @MockBean private Mailer mailer;

    private Account account;
    private String company;

    @BeforeEach
    void setUp() throws Exception {
        jdbc.update("UPDATE email_preferences SET emails_on = FALSE");
        when(mailer.isEnabled()).thenReturn(false);
        account = TestAccounts.register(mvc);
        jdbc.update("UPDATE users SET email_verified_at = now() WHERE email = ?", account.email());
        when(mailer.isEnabled()).thenReturn(true);
        company = "Co" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    void aDigestListsNewMatchesOnceAndNeverRepeatsThem() throws Exception {
        TestJobs.insert(jdbc, company, "Before the alert", Map.of());
        createAlert("All " + company, company).andExpect(status().isOk());
        TestJobs.insert(jdbc, company, "Backend Intern", Map.of());

        schedule.run(TODAY);
        schedule.run(TODAY.plus(10, ChronoUnit.MINUTES));
        assertThat(sent()).singleElement().satisfies(mail -> {
            assertThat(mail.subject()).isEqualTo("1 new job matches your alerts");
            assertThat(mail.text()).contains("Backend Intern, " + company).doesNotContain("Before the alert");
        });

        TestJobs.insert(jdbc, company, "Data Intern", Map.of());
        schedule.run(TODAY.plus(1, ChronoUnit.DAYS));
        assertThat(sent()).hasSize(2).last().satisfies(mail ->
                assertThat(mail.text()).contains("Data Intern").doesNotContain("Backend Intern"));
    }

    @Test
    void twoAlertsThatMatchTheSameJobListItOnce() throws Exception {
        createAlert("First", company);
        createAlert("Second", company, ",\"remote\":false,\"hideNoSponsorship\":true");
        TestJobs.insert(jdbc, company, "Backend Intern", Map.of());
        schedule.run(TODAY);
        assertThat(sent().getFirst().text().split("Backend Intern", -1)).hasSize(2);
    }

    @Test
    void aMergedCopyOfAJobAlreadySentIsNotNew() throws Exception {
        createAlert("All", company);
        UUID first = TestJobs.insert(jdbc, company, "Backend Intern", Map.of());
        schedule.run(TODAY);
        UUID kept = TestJobs.insert(jdbc, company, "Backend Intern", Map.of());
        jdbc.update("UPDATE jobs SET status = 'CLOSED', merged_into = ? WHERE id = ?", kept, first);
        schedule.run(TODAY.plus(1, ChronoUnit.DAYS));
        assertThat(sent()).hasSize(1);
    }

    @Test
    void nothingIsSentWhenNothingMatches() throws Exception {
        createAlert("All", company);
        schedule.run(TODAY);
        assertThat(sent()).isEmpty();
    }

    @Test
    void aFailedSendIsTriedAgainWithTheSameKeyAndContents() throws Exception {
        createAlert("All", company);
        TestJobs.insert(jdbc, company, "Backend Intern", Map.of());
        doThrow(new IllegalStateException("provider down")).when(mailer).send(any(MailMessage.class));
        schedule.run(TODAY);

        doNothing().when(mailer).send(any(MailMessage.class));
        TestJobs.insert(jdbc, company, "Data Intern", Map.of());
        schedule.run(TODAY.plus(10, ChronoUnit.MINUTES));
        schedule.run(TODAY.plus(20, ChronoUnit.MINUTES));

        List<MailMessage> attempts = sent();
        assertThat(attempts).hasSize(2);
        assertThat(attempts.get(1)).isEqualTo(attempts.get(0));
        assertThat(attempts.get(0).idempotencyKey()).startsWith("digest-");
    }

    @Test
    void jobsFromADigestThatNeverWentOutAppearInTheNextOne() throws Exception {
        createAlert("All", company);
        TestJobs.insert(jdbc, company, "Backend Intern", Map.of());
        doThrow(new IllegalStateException("provider down")).when(mailer).send(any(MailMessage.class));
        schedule.run(TODAY);
        jdbc.update("UPDATE alert_digests SET created_at = ? WHERE status = 'PENDING'", java.sql.Timestamp.from(TODAY.minus(1, ChronoUnit.DAYS)));
        schedule.run(TODAY.plus(10, ChronoUnit.MINUTES));

        doNothing().when(mailer).send(any(MailMessage.class));
        schedule.run(TODAY.plus(1, ChronoUnit.DAYS));
        assertThat(sent().getLast().text()).contains("Backend Intern");
    }

    @Test
    void oneClickStopsEmailsWithoutSigningIn() throws Exception {
        createAlert("All", company);
        TestJobs.insert(jdbc, company, "Backend Intern", Map.of());
        schedule.run(TODAY);
        String link = sent().getFirst().headers().get("List-Unsubscribe");
        String path = link.substring(link.indexOf("/api/"), link.length() - 1);
        mvc.perform(post(path).contentType(MediaType.APPLICATION_FORM_URLENCODED).content("List-Unsubscribe=One-Click"))
                .andExpect(status().isNoContent());

        TestJobs.insert(jdbc, company, "Data Intern", Map.of());
        schedule.run(TODAY.plus(1, ChronoUnit.DAYS));
        assertThat(sent()).hasSize(1);
        mvc.perform(get("/api/v1/alerts").cookie(account.session())).andExpect(jsonPath("$.emailsOn").value(false));
        mvc.perform(post("/api/v1/public/alerts/unsubscribe").param("key", UUID.randomUUID().toString())).andExpect(status().isNotFound());
    }

    @Test
    void aSavedJobThatClosesIsMentionedOnce() throws Exception {
        UUID alreadyClosed = save(TestJobs.insert(jdbc, company, "Closed long ago", Map.of()));
        jdbc.update("UPDATE jobs SET status = 'CLOSED' WHERE id = ?", alreadyClosed);
        send(put("/api/v1/alerts/preferences"), "{\"emailsOn\":true,\"closedJobNews\":true}").andExpect(status().isOk());
        UUID job = save(TestJobs.insert(jdbc, company, "Closing Intern", Map.of()));
        jdbc.update("UPDATE jobs SET status = 'CLOSED' WHERE id = ?", job);

        schedule.run(TODAY);
        schedule.run(TODAY.plus(1, ChronoUnit.DAYS));
        assertThat(sent()).singleElement().satisfies(mail -> {
            assertThat(mail.subject()).isEqualTo("A job you saved has closed");
            assertThat(mail.text()).contains("Closing Intern").doesNotContain("Closed long ago");
        });
    }

    @Test
    void alertsNeedAConfirmedEmailAndBelongToTheirOwner() throws Exception {
        createAlert("Mine", company);
        String id = com.jayway.jsonpath.JsonPath.read(mvc.perform(get("/api/v1/alerts").cookie(account.session()))
                .andReturn().getResponse().getContentAsString(), "$.alerts[0].alertId");
        Account owner = account;
        when(mailer.isEnabled()).thenReturn(false);
        account = TestAccounts.register(mvc);
        createAlert("Not confirmed", company).andExpect(status().isForbidden());

        mvc.perform(delete("/api/v1/alerts/" + id).header("Origin", TestAccounts.ORIGIN).cookie(account.session())).andExpect(status().isOk());
        mvc.perform(get("/api/v1/alerts").cookie(owner.session())).andExpect(jsonPath("$.alerts", hasSize(1)));
        mvc.perform(delete("/api/v1/alerts/" + id).header("Origin", TestAccounts.ORIGIN).cookie(owner.session()))
                .andExpect(jsonPath("$.alerts", hasSize(0)));
    }

    private UUID save(UUID jobId) throws Exception {
        send(post("/api/v1/saved-jobs"), "{\"jobId\":\"" + jobId + "\"}").andExpect(status().isOk());
        return jobId;
    }

    private ResultActions createAlert(String name, String search) throws Exception {
        return createAlert(name, search, "");
    }

    private ResultActions createAlert(String name, String search, String more) throws Exception {
        return send(post("/api/v1/alerts"), """
                {"name":"%s","criteria":{"entryTypes":["INTERN"],"roles":["SOFTWARE"],"search":"%s"%s}}""".formatted(name, search, more));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request.header("Origin", TestAccounts.ORIGIN).cookie(account.session())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private List<MailMessage> sent() {
        ArgumentCaptor<MailMessage> messages = ArgumentCaptor.forClass(MailMessage.class);
        org.mockito.Mockito.verify(mailer, atLeast(0)).send(messages.capture());
        return messages.getAllValues().stream().filter(mail -> mail.to().equals(account.email())).toList();
    }
}
