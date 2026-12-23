package dev.jobdog.backend.alert;

import dev.jobdog.backend.mail.Mailer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
public class DigestSchedule {

    private static final Duration KEEP_DIGESTS = Duration.ofDays(30);
    private static final Logger log = LoggerFactory.getLogger(DigestSchedule.class);

    private final DigestWriter writer;
    private final DigestSender sender;
    private final Mailer mailer;
    private final AlertProperties properties;

    public DigestSchedule(DigestWriter writer, DigestSender sender, Mailer mailer, AlertProperties properties) {
        this.writer = writer;
        this.sender = sender;
        this.mailer = mailer;
        this.properties = properties;
    }

    @Scheduled(initialDelay = 3, fixedDelay = 10, timeUnit = TimeUnit.MINUTES)
    public void run() {
        run(Instant.now());
    }

    void run(Instant now) {
        if (!mailer.isEnabled()) {
            return;
        }
        LocalDate today = now.atZone(ZoneOffset.UTC).toLocalDate();
        if (now.atZone(ZoneOffset.UTC).getHour() >= properties.sendAfterHourUtc()) {
            for (UUID userId : writer.usersDueOn(today)) {
                try {
                    writer.writeFor(userId, today);
                } catch (RuntimeException failure) {
                    log.error("Could not prepare a digest for {}", userId, failure);
                }
            }
        }
        sender.sendPending(now);
        sender.forgetOldDigests(now.minus(KEEP_DIGESTS));
    }
}
