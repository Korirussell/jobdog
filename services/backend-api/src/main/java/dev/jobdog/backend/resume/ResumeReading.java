package dev.jobdog.backend.resume;

import dev.jobdog.backend.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.UUID;

@Service
public class ResumeReading {

    private static final Logger log = LoggerFactory.getLogger(ResumeReading.class);

    private final ResumeRepository resumes;
    private final UserRepository users;
    private final PdfTextExtractor extractor;

    public ResumeReading(ResumeRepository resumes, UserRepository users, PdfTextExtractor extractor) {
        this.resumes = resumes;
        this.users = users;
        this.extractor = extractor;
    }

    @Async
    @TransactionalEventListener
    public void read(ResumeUploadedEvent event) {
        try {
            if (PdfTextExtractor.isReadable(extractor.extractText(event.getPdfBytes()))) {
                resumes.markRead(event.getResumeId());
            } else {
                giveBack(event.getResumeId(), FailureReason.NO_TEXT);
            }
        } catch (RuntimeException failure) {
            log.error("Could not read resume {}", event.getResumeId(), failure);
            giveBack(event.getResumeId(), FailureReason.INTERRUPTED);
        }
    }

    public void giveBack(UUID resumeId, FailureReason reason) {
        if (resumes.markFailed(resumeId, reason) > 0) {
            users.returnResumeCredit(resumeId);
            log.warn("Resume {} failed ({}). The upload was returned", resumeId, reason);
        }
    }
}
