package dev.jobdog.backend.alert;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.jobdog.backend.alert.AlertOverview.Alert;
import dev.jobdog.backend.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class AlertService {

    private static final int MOST_ALERTS = 10;

    private final JdbcTemplate jdbc;
    private final UserRepository users;
    private final ObjectMapper json;

    public AlertService(JdbcTemplate jdbc, UserRepository users, ObjectMapper json) {
        this.jdbc = jdbc;
        this.users = users;
        this.json = json;
    }

    @Transactional(readOnly = true)
    public AlertOverview overview(UUID userId) {
        List<Alert> alerts = jdbc.query("SELECT id, name, created_at FROM job_alerts WHERE user_id = ? ORDER BY created_at",
                (row, i) -> new Alert(row.getObject("id", UUID.class), row.getString("name"), row.getTimestamp("created_at").toInstant()),
                userId);
        return jdbc.query("SELECT emails_on, closed_job_news FROM email_preferences WHERE user_id = ?",
                        (row, i) -> new AlertOverview(row.getBoolean("emails_on"), row.getBoolean("closed_job_news"), alerts), userId)
                .stream().findFirst().orElseGet(() -> new AlertOverview(false, false, alerts));
    }

    @Transactional
    public AlertOverview create(UUID userId, String name, AlertCriteria criteria) {
        turnOn(userId);
        Integer existing = jdbc.queryForObject("SELECT count(*) FROM job_alerts WHERE user_id = ?", Integer.class, userId);
        if (existing != null && existing >= MOST_ALERTS) {
            throw new IllegalArgumentException("You can have " + MOST_ALERTS + " alerts. Delete one to add another.");
        }
        jdbc.update("""
                INSERT INTO job_alerts (id, user_id, name, criteria, created_at, updated_at)
                VALUES (?, ?, ?, ?::jsonb, now(), now()) ON CONFLICT (user_id, criteria) DO NOTHING
                """, UUID.randomUUID(), userId, name.trim(), write(criteria));
        jdbc.update("UPDATE email_preferences SET emails_on = TRUE WHERE user_id = ?", userId);
        return overview(userId);
    }

    @Transactional
    public AlertOverview setPreferences(UUID userId, boolean emailsOn, boolean closedJobNews) {
        if (emailsOn) {
            turnOn(userId);
        }
        if (emailsOn && closedJobNews) {
            ignoreJobsAlreadyClosed(userId);
        }
        jdbc.update("UPDATE email_preferences SET emails_on = ?, closed_job_news = ? WHERE user_id = ?", emailsOn, closedJobNews, userId);
        return overview(userId);
    }

    @Transactional
    public AlertOverview delete(UUID userId, UUID alertId) {
        jdbc.update("DELETE FROM job_alerts WHERE id = ? AND user_id = ?", alertId, userId);
        return overview(userId);
    }

    @Transactional
    public void unsubscribe(UUID key) {
        if (jdbc.update("UPDATE email_preferences SET emails_on = FALSE WHERE unsubscribe_key = ?", key) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "This link no longer works. Sign in to manage your emails.");
        }
    }

    private void turnOn(UUID userId) {
        users.findById(userId).filter(user -> user.isEmailVerified()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.FORBIDDEN, "Confirm your email address in Settings first."));
        jdbc.update("INSERT INTO email_preferences (user_id, unsubscribe_key) VALUES (?, ?) ON CONFLICT (user_id) DO NOTHING",
                userId, UUID.randomUUID());
        ignoreJobsAlreadyClosed(userId);
    }

    private void ignoreJobsAlreadyClosed(UUID userId) {
        jdbc.update("""
                UPDATE saved_jobs s SET closed_notice_at = now() FROM jobs j, email_preferences p
                WHERE s.user_id = ? AND s.closed_notice_at IS NULL AND j.id = s.job_id AND j.status = 'CLOSED'
                  AND p.user_id = s.user_id AND (p.last_checked_on IS NULL OR NOT p.closed_job_news OR NOT p.emails_on)
                """, userId);
    }

    private String write(AlertCriteria criteria) {
        try {
            return json.writeValueAsString(criteria);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Alert criteria could not be stored", exception);
        }
    }
}
