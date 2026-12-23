package dev.jobdog.backend.account;

import com.theokanning.openai.service.OpenAiService;
import dev.jobdog.backend.auth.session.SessionCookie;
import dev.jobdog.backend.auth.social.SocialLoginSuccessHandler;
import dev.jobdog.backend.mail.Mailer;
import dev.jobdog.backend.resume.StorageService;
import dev.jobdog.backend.support.IntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class AccountSecurityIntegrationTest {

    private static final String SITE = "https://jobdog.dev";
    private static final String PASSWORD = "correct horse battery";

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private SocialLoginSuccessHandler socialLogin;
    @MockBean private StorageService storage;
    @MockBean private OpenAiService openAi;
    @MockBean private Mailer mailer;

    @Test
    void registeringSomeoneElsesEmailGivesNoAccessOnceTheySignInWithGoogle() throws Exception {
        String email = newEmail();
        Cookie attacker = sessionFrom(register(email));
        String attackerToken = legacyTokenFrom(login(email, PASSWORD));
        mvc.perform(patch("/api/v1/auth/me").header(HttpHeaders.ORIGIN, SITE).cookie(attacker)
                .contentType(MediaType.APPLICATION_JSON).content("{\"shareResume\":true}")).andExpect(status().isOk());
        UUID userId = userIdOf(email);

        Cookie owner = sessionFrom(signInWithGoogle(email, true));

        mvc.perform(get("/api/v1/auth/me").cookie(attacker)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + attackerToken))
                .andExpect(status().isUnauthorized());
        assertThat(login(email, PASSWORD).getResponse().getStatus()).isEqualTo(400);
        mvc.perform(get("/api/v1/public/profile/" + userId)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/auth/me").cookie(owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userId.toString()))
                .andExpect(jsonPath("$.emailVerified").value(true))
                .andExpect(jsonPath("$.shareResume").value(false));
    }

    @Test
    void socialSignInWithoutAVerifiedEmailIsRefused() {
        String email = newEmail();
        MockHttpServletResponse response = signInWithGoogle(email, false);

        assertThat(response.getRedirectedUrl()).isEqualTo(SITE + "/login?error=email_unverified");
        assertThat(response.getHeader(HttpHeaders.SET_COOKIE)).isNull();
        assertThat(countUsers(email)).isZero();
    }

    @Test
    void socialSignInKeepsTheSessionOutOfTheUrl() {
        MockHttpServletResponse response = signInWithGoogle(newEmail(), true);

        assertThat(response.getRedirectedUrl()).isEqualTo(SITE + "/auth/callback");
        assertThat(response.getHeader(HttpHeaders.SET_COOKIE))
                .contains("HttpOnly").contains("Secure").contains("SameSite=Lax");
    }

    @Test
    void returningSocialUserIsRecognisedAfterTheirProviderEmailChanges() throws Exception {
        String subject = UUID.randomUUID().toString();
        String original = newEmail();
        signInWithGoogle(subject, original, true);
        Cookie session = sessionFrom(signInWithGoogle(subject, newEmail(), true));

        mvc.perform(get("/api/v1/auth/me").cookie(session)).andExpect(jsonPath("$.email").value(original));
    }

    @Test
    void gitHubPlaceholderAccountMovesToTheVerifiedEmail() throws Exception {
        String login = "dev" + UUID.randomUUID().toString().substring(0, 8);
        UUID userId = insertSocialUser(login + "@users.noreply.github.com");
        String email = newEmail();

        Cookie session = sessionFrom(signIn("github", "id", Map.of(
                "id", login.hashCode(), "login", login, "jobdog_verified_emails", List.of(email))));

        mvc.perform(get("/api/v1/auth/me").cookie(session))
                .andExpect(jsonPath("$.userId").value(userId.toString()))
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    void verificationLinkAloneDoesNotVerifyAnAccountSomeoneElseCreated() throws Exception {
        when(mailer.isEnabled()).thenReturn(true);
        String email = newEmail();
        assertThat(register(email).getResponse().getContentAsString()).contains("CHECK_EMAIL");
        String token = tokenMailedTo(email);

        mvc.perform(json(post("/api/v1/auth/email/verify"), Map.of("token", token))).andExpect(status().isForbidden());
        mvc.perform(json(post("/api/v1/auth/email/verify"), Map.of("token", token, "password", PASSWORD)))
                .andExpect(status().isNoContent());
        mvc.perform(json(post("/api/v1/auth/email/verify"), Map.of("token", token, "password", PASSWORD)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registrationAndResetDoNotRevealWhetherAnEmailHasAnAccount() throws Exception {
        when(mailer.isEnabled()).thenReturn(true);
        String known = newEmail();
        String first = register(known).getResponse().getContentAsString();
        String second = register(known).getResponse().getContentAsString();
        assertThat(second).isEqualTo(first);

        String knownReset = forgot(known).getResponse().getContentAsString();
        String unknownReset = forgot(newEmail()).getResponse().getContentAsString();
        assertThat(knownReset).isEqualTo(unknownReset);
    }

    @Test
    void passwordResetEndsEverySessionAndWorksOnce() throws Exception {
        String email = newEmail();
        Cookie oldSession = sessionFrom(register(email));
        when(mailer.isEnabled()).thenReturn(true);
        forgot(email);
        String token = tokenMailedTo(email);
        String newPassword = "another long password";

        mvc.perform(json(post("/api/v1/auth/password/reset"), Map.of("token", token, "password", newPassword)))
                .andExpect(status().isNoContent());
        mvc.perform(json(post("/api/v1/auth/password/reset"), Map.of("token", token, "password", "third password")))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/v1/auth/me").cookie(oldSession)).andExpect(status().isUnauthorized());
        assertThat(login(email, PASSWORD).getResponse().getStatus()).isEqualTo(400);
        assertThat(login(email, newPassword).getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void logoutEndsTheSession() throws Exception {
        Cookie session = sessionFrom(register(newEmail()));
        mvc.perform(post("/api/v1/auth/logout").header(HttpHeaders.ORIGIN, SITE).cookie(session))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge(SessionCookie.NAME, 0));
        mvc.perform(get("/api/v1/auth/me").cookie(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void oldTokenCanBeExchangedForACookie() throws Exception {
        String email = newEmail();
        register(email);
        String token = legacyTokenFrom(login(email, PASSWORD));

        MvcResult upgraded = mvc.perform(post("/api/v1/auth/session/upgrade")
                .header(HttpHeaders.ORIGIN, SITE).header(HttpHeaders.AUTHORIZATION, "Bearer " + token)).andReturn();

        mvc.perform(get("/api/v1/auth/me").cookie(sessionFrom(upgraded))).andExpect(status().isOk());
    }

    @Test
    void stateChangesFromOtherSitesAreRefused() throws Exception {
        Cookie session = sessionFrom(register(newEmail()));

        mvc.perform(post("/api/v1/auth/logout").header(HttpHeaders.ORIGIN, "https://evil.example").cookie(session))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/auth/logout").cookie(session)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/auth/me").cookie(session)).andExpect(status().isOk());
    }

    @Test
    void forgedAddressHeadersDoNotBypassTheSignInLimit() throws Exception {
        String email = newEmail();
        for (int attempt = 0; attempt < 5; attempt++) {
            assertThat(loginFrom("10.1.1." + attempt, email).getResponse().getStatus()).isEqualTo(400);
        }
        assertThat(loginFrom("10.9.9.9", email).getResponse().getStatus()).isEqualTo(429);
    }

    @Test
    void scorePageExistsOnlyWhileSharingIsOn() throws Exception {
        String email = newEmail();
        Cookie session = sessionFrom(register(email));
        String page = "/api/v1/public/profile/" + userIdOf(email);

        mvc.perform(get(page)).andExpect(status().isNotFound());
        setVisibility(session, "PUBLIC");
        mvc.perform(get(page)).andExpect(status().isOk());
        setVisibility(session, "PRIVATE");
        mvc.perform(get(page)).andExpect(status().isNotFound());
    }

    @Test
    void deletingAnAccountRemovesEveryRowAndFile() throws Exception {
        String email = newEmail();
        Cookie session = sessionFrom(register(email));
        UUID userId = userIdOf(email);
        UUID resumeId = seedEveryTable(userId);
        List<Map<String, Object>> references = referencesTo("users");
        references.forEach(reference -> assertThat(countRows(reference, userId))
                .as("seed data for %s", reference).isPositive());

        deleteAccount(session, email, "wrong password").andExpect(status().isForbidden());
        deleteAccount(session, email, PASSWORD).andExpect(status().isNoContent());

        references.forEach(reference -> assertThat(countRows(reference, userId)).as("%s", reference).isZero());
        referencesTo("resumes").forEach(reference -> assertThat(countRows(reference, resumeId)).as("%s", reference).isZero());
        assertThat(countUsers(email)).isZero();
        verify(storage).deleteObject("resumes/" + userId + "/cv.pdf");
        verify(storage).deleteAllWithPrefix("resumes/" + userId + "/");
        mvc.perform(get("/api/v1/auth/me").cookie(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void accountIsKeptWhenItsFilesCannotBeDeleted() throws Exception {
        String email = newEmail();
        Cookie session = sessionFrom(register(email));
        doThrow(new IllegalStateException("storage offline")).when(storage).deleteAllWithPrefix(anyString());

        deleteAccount(session, email, PASSWORD).andExpect(status().isBadGateway());

        assertThat(countUsers(email)).isEqualTo(1);
    }

    private org.springframework.test.web.servlet.ResultActions deleteAccount(Cookie session, String email, String password)
            throws Exception {
        return mvc.perform(json(post("/api/v1/account/delete"), Map.of("confirmEmail", email, "password", password))
                .cookie(session));
    }

    private void setVisibility(Cookie session, String visibility) throws Exception {
        mvc.perform(json(patch("/api/v1/auth/me"), Map.of("profileVisibility", visibility)).cookie(session))
                .andExpect(status().isOk());
    }

    private MvcResult register(String email) throws Exception {
        return mvc.perform(json(post("/api/v1/auth/register"),
                Map.of("email", email, "password", PASSWORD, "displayName", "Test Person"))
                .with(fromUniqueAddress())).andReturn();
    }

    private MvcResult login(String email, String password) throws Exception {
        return mvc.perform(json(post("/api/v1/auth/login"), Map.of("email", email, "password", password))
                .with(fromUniqueAddress())).andReturn();
    }

    private MvcResult loginFrom(String forgedAddress, String email) throws Exception {
        return mvc.perform(json(post("/api/v1/auth/login"), Map.of("email", email, "password", "wrong password"))
                .header("X-Forwarded-For", forgedAddress + ", 203.0.113.77")).andReturn();
    }

    private MvcResult forgot(String email) throws Exception {
        return mvc.perform(json(post("/api/v1/auth/password/forgot"), Map.of("email", email))
                .with(fromUniqueAddress())).andExpect(status().isAccepted()).andReturn();
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor fromUniqueAddress() {
        return request -> {
            request.setRemoteAddr("198.51.100." + (int) (Math.random() * 250 + 1));
            return request;
        };
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, Map<String, String> body)
            throws Exception {
        return request.header(HttpHeaders.ORIGIN, SITE).contentType(MediaType.APPLICATION_JSON)
                .content(new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(body));
    }

    private MockHttpServletResponse signInWithGoogle(String email, boolean verified) {
        return signInWithGoogle(UUID.randomUUID().toString(), email, verified);
    }

    private MockHttpServletResponse signInWithGoogle(String subject, String email, boolean verified) {
        return signIn("google", "sub", Map.of("sub", subject, "email", email, "email_verified", verified, "name", "Owner"));
    }

    private MockHttpServletResponse signIn(String provider, String nameAttribute, Map<String, Object> attributes) {
        var user = new DefaultOAuth2User(AuthorityUtils.createAuthorityList("ROLE_USER"), attributes, nameAttribute);
        var response = new MockHttpServletResponse();
        try {
            socialLogin.onAuthenticationSuccess(new MockHttpServletRequest(), response,
                    new OAuth2AuthenticationToken(user, user.getAuthorities(), provider));
        } catch (java.io.IOException exception) {
            throw new IllegalStateException(exception);
        }
        return response;
    }

    private static Cookie sessionFrom(MvcResult result) {
        return sessionFrom(result.getResponse());
    }

    private static Cookie sessionFrom(MockHttpServletResponse response) {
        Matcher matcher = Pattern.compile(SessionCookie.NAME + "=([^;]+)")
                .matcher(String.valueOf(response.getHeader(HttpHeaders.SET_COOKIE)));
        assertThat(matcher.find()).as("session cookie in response").isTrue();
        return new Cookie(SessionCookie.NAME, matcher.group(1));
    }

    private static String legacyTokenFrom(MvcResult result) throws Exception {
        return new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private String tokenMailedTo(String email) {
        ArgumentCaptor<String> text = ArgumentCaptor.forClass(String.class);
        verify(mailer, timeout(5000)).send(eq(email), anyString(), text.capture());
        Matcher matcher = Pattern.compile("#token=(\\S+)").matcher(text.getValue());
        assertThat(matcher.find()).isTrue();
        waitUntilCommitted();
        return matcher.group(1);
    }

    private static void waitUntilCommitted() {
        try {
            Thread.sleep(250);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private static String newEmail() {
        return "person-" + UUID.randomUUID() + "@example.com";
    }

    private UUID userIdOf(String email) {
        return jdbc.queryForObject("SELECT id FROM users WHERE email = ?", UUID.class, email);
    }

    private int countUsers(String email) {
        return jdbc.queryForObject("SELECT count(*) FROM users WHERE email = ?", Integer.class, email);
    }

    private UUID insertSocialUser(String email) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO users (id, email, password_hash, display_name, role, email_verified_at, created_at, updated_at) "
                + "VALUES (?, ?, 'OAUTH2_LOGIN', 'Dev', 'USER', now(), now(), now())", id, email);
        return id;
    }

    private List<Map<String, Object>> referencesTo(String table) {
        return jdbc.queryForList("""
                SELECT c.conrelid::regclass::text AS source, a.attname AS source_column
                FROM pg_constraint c
                JOIN pg_attribute a ON a.attrelid = c.conrelid AND a.attnum = ANY (c.conkey)
                WHERE c.contype = 'f' AND c.confrelid = ?::regclass
                """, table);
    }

    private int countRows(Map<String, Object> reference, UUID id) {
        return jdbc.queryForObject("SELECT count(*) FROM %s WHERE %s = ?"
                .formatted(reference.get("source"), reference.get("source_column")), Integer.class, id);
    }

    private UUID seedEveryTable(UUID userId) {
        UUID jobId = UUID.randomUUID();
        UUID resumeId = UUID.randomUUID();
        UUID applicationId = UUID.randomUUID();
        jdbc.update("INSERT INTO jobs (id, source, source_url, title, company, description_text, description_hash, status, "
                + "scraped_at, created_at, updated_at) VALUES (?, 'test', ?, 'Intern', 'Acme', 'x', 'x', 'ACTIVE', now(), now(), now())",
                jobId, "https://example.com/" + jobId);
        jdbc.update("INSERT INTO resumes (id, user_id, storage_key, original_filename, content_type, file_size_bytes, "
                + "checksum_sha256, status, uploaded_at, created_at, updated_at) "
                + "VALUES (?, ?, ?, 'cv.pdf', 'application/pdf', 1, 'x', 'PARSED', now(), now(), now())",
                resumeId, userId, "resumes/" + userId + "/cv.pdf");
        jdbc.update("INSERT INTO resume_profiles (id, resume_id, skills, created_at, updated_at) "
                + "VALUES (gen_random_uuid(), ?, '[]', now(), now())", resumeId);
        jdbc.update("INSERT INTO resume_analyses (id, resume_id, user_level, overall_score, ats_score, summary_verdict, "
                + "analyzed_at, created_at, updated_at) VALUES (gen_random_uuid(), ?, 'INTERN', 50, 50, 'x', now(), now(), now())", resumeId);
        jdbc.update("INSERT INTO applications (id, user_id, job_id, resume_id, status, applied_at, created_at, updated_at) "
                + "VALUES (?, ?, ?, ?, 'SCORED', now(), now(), now())", applicationId, userId, jobId, resumeId);
        jdbc.update("INSERT INTO application_scores (id, application_id, match_score, match_breakdown, benchmark_state, "
                + "applicant_count, scored_at, created_at, updated_at) "
                + "VALUES (gen_random_uuid(), ?, 1, '{}', 'EARLY_APPLICANT', 1, now(), now(), now())", applicationId);
        jdbc.update("INSERT INTO roast_history (id, user_id, resume_id, job_id, brutal_roast_text, top_dog_rank, tier_name, "
                + "roasted_at, created_at, updated_at) VALUES (gen_random_uuid(), ?, ?, ?, 'x', 1, 'x', now(), now(), now())",
                userId, resumeId, jobId);
        jdbc.update("INSERT INTO saved_jobs (id, user_id, job_id, saved_at, created_at, updated_at) "
                + "VALUES (gen_random_uuid(), ?, ?, now(), now(), now())", userId, jobId);
        jdbc.update("INSERT INTO ghost_reports (id, user_id, company, job_id, reported_at, created_at, updated_at) "
                + "VALUES (gen_random_uuid(), ?, 'Acme', ?, now(), now(), now())", userId, jobId);
        jdbc.update("INSERT INTO job_reports (id, job_id, user_id, verdict, created_at, updated_at) "
                + "VALUES (gen_random_uuid(), ?, ?, 'WORKS', now(), now())", jobId, userId);
        jdbc.update("INSERT INTO account_tokens (id, user_id, purpose, token_hash, expires_at, created_at, updated_at) "
                + "VALUES (gen_random_uuid(), ?, 'VERIFY_EMAIL', ?, now(), now(), now())", userId, userId.toString());
        jdbc.update("INSERT INTO social_identities (id, user_id, provider, subject, created_at, updated_at) "
                + "VALUES (gen_random_uuid(), ?, 'google', ?, now(), now())", userId, userId.toString());
        jdbc.update("INSERT INTO email_preferences (user_id, unsubscribe_key) VALUES (?, gen_random_uuid())", userId);
        jdbc.update("INSERT INTO job_alerts (id, user_id, name, criteria, created_at, updated_at) "
                + "VALUES (gen_random_uuid(), ?, 'x', '{}', now(), now())", userId);
        jdbc.update("INSERT INTO alert_digests (id, user_id, day, status, subject) "
                + "VALUES (gen_random_uuid(), ?, current_date, 'SENT', 'x')", userId);
        jdbc.update("INSERT INTO alert_deliveries (user_id, job_id) VALUES (?, ?)", userId, jobId);
        return resumeId;
    }
}
