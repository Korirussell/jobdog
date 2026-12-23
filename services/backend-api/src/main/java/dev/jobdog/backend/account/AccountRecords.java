package dev.jobdog.backend.account;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Repository
public class AccountRecords {

    private static final List<String> DELETES_IN_ORDER = List.of(
            "DELETE FROM application_scores WHERE application_id IN (SELECT id FROM applications WHERE user_id = ?)",
            "DELETE FROM applications WHERE user_id = ?",
            "DELETE FROM roast_history WHERE user_id = ?",
            "DELETE FROM resume_analyses WHERE resume_id IN (SELECT id FROM resumes WHERE user_id = ?)",
            "DELETE FROM resume_profiles WHERE resume_id IN (SELECT id FROM resumes WHERE user_id = ?)",
            "DELETE FROM resumes WHERE user_id = ?",
            "DELETE FROM alert_deliveries WHERE user_id = ?",
            "DELETE FROM alert_digests WHERE user_id = ?",
            "DELETE FROM job_alerts WHERE user_id = ?",
            "DELETE FROM email_preferences WHERE user_id = ?",
            "DELETE FROM saved_jobs WHERE user_id = ?",
            "DELETE FROM ghost_reports WHERE user_id = ?",
            "DELETE FROM job_reports WHERE user_id = ?",
            "DELETE FROM account_tokens WHERE user_id = ?",
            "DELETE FROM social_identities WHERE user_id = ?",
            "DELETE FROM user_sessions WHERE user_id = ?",
            "DELETE FROM users WHERE id = ?"
    );

    private final JdbcTemplate jdbc;

    public AccountRecords(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<String> findResumeStorageKeys(UUID userId) {
        return jdbc.queryForList("SELECT storage_key FROM resumes WHERE user_id = ?", String.class, userId);
    }

    @Transactional
    public void deleteAll(UUID userId) {
        DELETES_IN_ORDER.forEach(sql -> jdbc.update(sql, userId));
    }
}
