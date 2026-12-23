package dev.jobdog.backend.alert;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.jobdog.backend.alert.DigestContent.ClosedJob;
import dev.jobdog.backend.config.AppOAuthProperties;
import dev.jobdog.backend.job.JobEntity;
import dev.jobdog.backend.job.JobService;
import org.springframework.data.domain.Page;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Component
public class DigestWriter {

    private static final int PAGE_SIZE = 100;
    private static final int MOST_PAGES = 10;

    private final JdbcTemplate jdbc;
    private final JobService jobs;
    private final ObjectMapper json;
    private final AppOAuthProperties site;

    public DigestWriter(JdbcTemplate jdbc, JobService jobs, ObjectMapper json, AppOAuthProperties site) {
        this.jdbc = jdbc;
        this.jobs = jobs;
        this.json = json;
        this.site = site;
    }

    public List<UUID> usersDueOn(LocalDate day) {
        return jdbc.queryForList("""
                SELECT p.user_id FROM email_preferences p JOIN users u ON u.id = p.user_id
                WHERE p.emails_on AND u.email_verified_at IS NOT NULL
                  AND (p.last_checked_on IS NULL OR p.last_checked_on < ?)
                  AND (p.closed_job_news OR EXISTS (SELECT 1 FROM job_alerts a WHERE a.user_id = p.user_id))
                ORDER BY p.user_id
                """, UUID.class, day);
    }

    @Transactional
    public void writeFor(UUID userId, Instant now) {
        LocalDate day = now.atZone(ZoneOffset.UTC).toLocalDate();
        int claimed = jdbc.update("UPDATE email_preferences SET last_checked_on = ? WHERE user_id = ? "
                + "AND (last_checked_on IS NULL OR last_checked_on < ?)", day, userId, day);
        if (claimed == 0) {
            return;
        }
        Map<String, List<JobEntity>> newJobs = newJobsFor(userId);
        List<SavedClosed> closed = closedJobsFor(userId);
        if (newJobs.isEmpty() && closed.isEmpty()) {
            return;
        }

        UUID digestId = UUID.randomUUID();
        DigestContent content = DigestContent.of(newJobs, closed.stream().map(SavedClosed::job).toList(), site.frontendBaseUrl());
        jdbc.update("INSERT INTO alert_digests (id, user_id, day, status, subject, body, created_at) VALUES (?, ?, ?, 'PENDING', ?, ?, ?)",
                digestId, userId, day, content.subject(), content.body(), Timestamp.from(now));
        newJobs.values().stream().flatMap(List::stream).forEach(job ->
                jdbc.update("INSERT INTO alert_deliveries (user_id, job_id, digest_id) VALUES (?, ?, ?)", userId, job.getId(), digestId));
        closed.forEach(saved -> jdbc.update("UPDATE saved_jobs SET closed_notice_at = now(), closed_notice_digest = ? WHERE id = ?",
                digestId, saved.id()));
    }

    private Map<String, List<JobEntity>> newJobsFor(UUID userId) {
        Set<UUID> known = new HashSet<>(jdbc.queryForList("""
                SELECT d.job_id FROM alert_deliveries d WHERE d.user_id = ?
                UNION SELECT j.merged_into FROM alert_deliveries d JOIN jobs j ON j.id = d.job_id
                WHERE d.user_id = ? AND j.merged_into IS NOT NULL
                UNION SELECT a.job_id FROM applications a WHERE a.user_id = ? AND a.job_id IS NOT NULL
                """, UUID.class, userId, userId, userId));
        Map<String, List<JobEntity>> found = new LinkedHashMap<>();
        for (StoredAlert alert : jdbc.query("SELECT name, criteria, created_at FROM job_alerts WHERE user_id = ? ORDER BY created_at",
                (row, i) -> new StoredAlert(row.getString("name"), read(row.getString("criteria")), row.getTimestamp("created_at").toInstant()),
                userId)) {
            List<JobEntity> fresh = matches(alert).stream().filter(job -> known.add(job.getId())).toList();
            if (!fresh.isEmpty()) {
                found.computeIfAbsent(alert.name(), name -> new ArrayList<>()).addAll(fresh);
            }
        }
        return found;
    }

    private List<JobEntity> matches(StoredAlert alert) {
        List<JobEntity> matches = new ArrayList<>();
        for (int page = 0; page < MOST_PAGES; page++) {
            Page<JobEntity> found = jobs.findOpenJobs(alert.criteria().toFilter(page, PAGE_SIZE), alert.createdAt());
            matches.addAll(found.getContent());
            if (!found.hasNext()) {
                break;
            }
        }
        return matches;
    }

    private List<SavedClosed> closedJobsFor(UUID userId) {
        return jdbc.query("""
                SELECT s.id, j.title, j.company
                FROM saved_jobs s
                JOIN email_preferences p ON p.user_id = s.user_id AND p.closed_job_news
                JOIN jobs j ON j.id = s.job_id AND j.status = 'CLOSED'
                LEFT JOIN jobs kept ON kept.id = j.merged_into
                WHERE s.user_id = ? AND s.closed_notice_at IS NULL AND (kept.id IS NULL OR kept.status = 'CLOSED')
                ORDER BY s.saved_at
                """, (row, i) -> new SavedClosed(row.getObject("id", UUID.class), new ClosedJob(row.getString("title"), row.getString("company"))),
                userId);
    }

    private AlertCriteria read(String criteria) {
        try {
            return json.readValue(criteria, AlertCriteria.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Stored alert criteria could not be read", exception);
        }
    }

    private record StoredAlert(String name, AlertCriteria criteria, Instant createdAt) {
    }

    private record SavedClosed(UUID id, ClosedJob job) {
    }
}
