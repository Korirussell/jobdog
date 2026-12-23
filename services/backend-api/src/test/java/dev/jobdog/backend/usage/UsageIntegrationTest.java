package dev.jobdog.backend.usage;

import com.theokanning.openai.service.OpenAiService;
import dev.jobdog.backend.resume.StorageService;
import dev.jobdog.backend.support.IntegrationTest;
import dev.jobdog.backend.support.TestAccounts;
import dev.jobdog.backend.support.TestAccounts.Account;
import dev.jobdog.backend.support.TestJobs;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class UsageIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @MockBean private StorageService storage;
    @MockBean private OpenAiService openAi;

    @Test
    void countsReachTheAdminPageAndHoldNothingAboutThePerson() throws Exception {
        mvc.perform(post("/api/v1/public/usage/VISIT")).andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/public/usage/VISIT")).andExpect(status().isNoContent());
        assertThat(jdbc.queryForList("SELECT column_name FROM information_schema.columns WHERE table_name = 'usage_counts'", String.class))
                .containsExactlyInAnyOrder("day", "event", "count");

        Account admin = TestAccounts.register(mvc);
        mvc.perform(get("/api/v1/admin/overview").cookie(admin.session())).andExpect(status().isForbidden());
        jdbc.update("UPDATE users SET role = 'ADMIN' WHERE email = ?", admin.email());
        mvc.perform(get("/api/v1/admin/overview").cookie(admin.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weeks", hasSize(8)))
                .andExpect(jsonPath("$.weeks[0].visits", greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.returns.eligible7d").exists());
    }

    @Test
    void theOpenIndexListsEveryOpenJobAndNoClosedOne() throws Exception {
        String open = TestJobs.insert(jdbc, "Acme", "Open", Map.of()).toString();
        String closed = TestJobs.insert(jdbc, "Acme", "Closed", Map.of("status", "CLOSED")).toString();
        Integer count = jdbc.queryForObject("SELECT count(*) FROM jobs WHERE status = 'ACTIVE'", Integer.class);
        mvc.perform(get("/api/v1/jobs/open-index"))
                .andExpect(jsonPath("$", hasSize(count)))
                .andExpect(jsonPath("$[*].jobId", hasItem(open)))
                .andExpect(jsonPath("$[*].jobId", not(hasItem(closed))));
    }
}
