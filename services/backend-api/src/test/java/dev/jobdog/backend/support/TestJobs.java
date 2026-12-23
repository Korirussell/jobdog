package dev.jobdog.backend.support;

import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;
import java.util.UUID;

public final class TestJobs {

    private TestJobs() {
    }

    public static UUID insert(JdbcTemplate jdbc, String company, String title, Map<String, Object> columns) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO jobs (id, source, source_url, title, company, location, description_text, description_hash,
                                  status, entry_type, employment_type, posted_at, scraped_at, created_at, updated_at)
                VALUES (?, 'greenhouse', ?, ?, ?, 'Austin, TX', 'Build things', 'hash', 'ACTIVE', 'INTERN', 'INTERNSHIP',
                        now(), now(), now(), now())
                """, id, "https://jobs.example.com/" + id, title, company);
        columns.forEach((column, value) -> jdbc.update("UPDATE jobs SET " + column + " = ? WHERE id = ?", value, id));
        return id;
    }
}
