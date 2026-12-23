package dev.jobdog.backend.resume;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class StuckResumes {

    private static final Duration LONGEST_READ = Duration.ofMinutes(15);

    private final ResumeRepository resumes;
    private final ResumeParsingTransactionHelper parsing;

    public StuckResumes(ResumeRepository resumes, ResumeParsingTransactionHelper parsing) {
        this.resumes = resumes;
        this.parsing = parsing;
    }

    @Scheduled(initialDelay = 1, fixedDelay = 10, timeUnit = TimeUnit.MINUTES)
    public void giveUp() {
        resumes.findByStatusInAndUploadedAtBefore(
                        List.of(ResumeStatus.UPLOADED, ResumeStatus.PROCESSING), Instant.now().minus(LONGEST_READ))
                .forEach(resume -> parsing.markFailed(resume.getId(), FailureReason.INTERRUPTED));
    }
}
