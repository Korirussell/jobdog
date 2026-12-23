package dev.jobdog.backend.alert;

import dev.jobdog.backend.config.AppOAuthProperties;
import dev.jobdog.backend.mail.MailMessage;
import dev.jobdog.backend.mail.Mailer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class DigestSender {

    // Resend remembers an idempotency key for 24 hours. After that a retry could arrive twice.
    private static final Duration RETRY_FOR = Duration.ofHours(23);
    private static final Logger log = LoggerFactory.getLogger(DigestSender.class);

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;
    private final Mailer mailer;
    private final AppOAuthProperties site;
    private final AlertProperties properties;

    public DigestSender(JdbcTemplate jdbc, TransactionTemplate transaction, Mailer mailer, AppOAuthProperties site, AlertProperties properties) {
        this.jdbc = jdbc;
        this.transaction = transaction;
        this.mailer = mailer;
        this.site = site;
        this.properties = properties;
    }

    public void sendPending(Instant now) {
        jdbc.update("UPDATE alert_digests d SET status = 'CANCELLED', body = NULL FROM email_preferences p "
                + "WHERE d.status = 'PENDING' AND p.user_id = d.user_id AND NOT p.emails_on");
        for (Pending digest : pending()) {
            if (digest.createdAt().isBefore(now.minus(RETRY_FOR))) {
                giveUp(digest.id());
                continue;
            }
            try {
                mailer.send(message(digest));
                jdbc.update("UPDATE alert_digests SET status = 'SENT', sent_at = now(), body = NULL WHERE id = ?", digest.id());
            } catch (RuntimeException failure) {
                jdbc.update("UPDATE alert_digests SET attempts = attempts + 1 WHERE id = ?", digest.id());
                log.warn("Digest {} was not sent ({}), trying again later", digest.id(), failure.getClass().getSimpleName());
            }
        }
    }

    private List<Pending> pending() {
        return jdbc.query("""
                SELECT d.id, d.subject, d.body, d.created_at, u.email, p.unsubscribe_key
                FROM alert_digests d JOIN users u ON u.id = d.user_id JOIN email_preferences p ON p.user_id = d.user_id
                WHERE d.status = 'PENDING' ORDER BY d.created_at LIMIT 500
                """, (row, i) -> new Pending(row.getObject("id", UUID.class), row.getString("email"), row.getString("subject"),
                row.getString("body"), row.getObject("unsubscribe_key", UUID.class), row.getTimestamp("created_at").toInstant()));
    }

    private MailMessage message(Pending digest) {
        String text = digest.body() + "You get this because you asked JobDog for email alerts.\n"
                + "Change your alerts: " + site.frontendBaseUrl() + "/alerts\n"
                + "Stop these emails: " + site.frontendBaseUrl() + "/unsubscribe#token=" + digest.unsubscribeKey() + "\n";
        return new MailMessage(digest.email(), digest.subject(), text, "digest-" + digest.id(), Map.of(
                "List-Unsubscribe", "<" + properties.apiBaseUrl() + "/api/v1/public/alerts/unsubscribe?key=" + digest.unsubscribeKey() + ">",
                "List-Unsubscribe-Post", "List-Unsubscribe=One-Click"));
    }

    private void giveUp(UUID digestId) {
        transaction.executeWithoutResult(status -> {
            jdbc.update("DELETE FROM alert_deliveries WHERE digest_id = ?", digestId);
            jdbc.update("UPDATE saved_jobs SET closed_notice_at = NULL, closed_notice_digest = NULL WHERE closed_notice_digest = ?", digestId);
            jdbc.update("UPDATE alert_digests SET status = 'FAILED', body = NULL WHERE id = ?", digestId);
        });
        log.error("Digest {} could not be sent for a day. Its jobs go into the next one", digestId);
    }

    void forgetOldDigests(Instant before) {
        jdbc.update("DELETE FROM alert_digests WHERE status <> 'PENDING' AND created_at < ?", Timestamp.from(before));
    }

    private record Pending(UUID id, String email, String subject, String body, UUID unsubscribeKey, Instant createdAt) {
    }
}
