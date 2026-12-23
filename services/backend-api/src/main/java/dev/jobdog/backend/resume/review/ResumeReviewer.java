package dev.jobdog.backend.resume.review;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.theokanning.openai.completion.chat.ChatMessage;
import dev.jobdog.backend.resume.privacy.RedactedResume;
import dev.jobdog.backend.resume.privacy.ResumeRedactor;
import dev.jobdog.backend.resume.privacy.UntrustedResume;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import java.util.List;

@Component
public class ResumeReviewer {

    public static final int MAX_CHARACTERS = 30_000;

    private static final Logger log = LoggerFactory.getLogger(ResumeReviewer.class);
    private static final String INSTRUCTIONS = ReviewResources.read("instructions.txt");

    private final ReviewModel model;
    private final ResumeRedactor redactor;
    private final ObjectMapper json = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public ResumeReviewer(ReviewModel model, ResumeRedactor redactor) {
        this.model = model;
        this.redactor = redactor;
    }

    public Review review(String resumeText, CandidateLevel level, String targetRole, String... knownNames) {
        RedactedResume redacted = redactor.redact(resumeText, knownNames);
        String text = redacted.text();
        String read = text.substring(0, Math.min(text.length(), MAX_CHARACTERS));
        List<ChatMessage> messages = List.of(
                new ChatMessage("system", INSTRUCTIONS + "\n" + UntrustedResume.RULE),
                new ChatMessage("user", "The candidate is applying for " + level.description() + ". Target role: " + targetRole
                        + ". The resume is in the next message."),
                UntrustedResume.message(read));

        ReviewAnswer answer = ask(messages, redacted);
        return new Review(ScorePart.overall(answer.scores()), withSafeRewrites(answer, resumeText), read.length(), text.length());
    }

    private ReviewAnswer ask(List<ChatMessage> messages, RedactedResume redacted) {
        try {
            return read(model.answer(messages), redacted);
        } catch (IllegalArgumentException unusable) {
            log.warn("Asking for the review again: {}", unusable.getMessage());
        } catch (RestClientException unavailable) {
            log.error("The review model is unavailable: {}", unavailable.getClass().getSimpleName());
            throw new ReviewUnavailableException(unavailable);
        }
        try {
            return read(model.answer(messages), redacted);
        } catch (IllegalArgumentException | RestClientException unusable) {
            throw new ReviewUnavailableException(unusable);
        }
    }

    private ReviewAnswer read(String answer, RedactedResume redacted) {
        try {
            return json.readValue(redacted.restoreIntoJson(answer), ReviewAnswer.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Unusable review: not in the agreed format");
        }
    }

    private static ReviewAnswer withSafeRewrites(ReviewAnswer answer, String resumeText) {
        List<ReviewAnswer.Bullet> bullets = answer.bullets().stream()
                .filter(bullet -> RewriteGuard.containsText(resumeText, bullet.original()))
                .map(bullet -> new ReviewAnswer.Bullet(bullet.original(), bullet.score(), bullet.issue(),
                        RewriteGuard.safeRewrite(bullet.original(), bullet.improved(), resumeText).orElse("")))
                .toList();
        return answer.withBullets(bullets);
    }

    public record Review(int overallScore, ReviewAnswer answer, int charactersRead, int charactersTotal) {
    }

    public static class ReviewUnavailableException extends RuntimeException {
        ReviewUnavailableException(Throwable cause) {
            super("We could not finish this review and saved nothing. Try again in a minute.", cause);
        }
    }
}
