package dev.jobdog.backend.resume;

import dev.jobdog.backend.resume.review.CandidateLevel;
import dev.jobdog.backend.resume.review.ResumeReviewer;
import dev.jobdog.backend.resume.review.ResumeReviewer.Review;
import dev.jobdog.backend.resume.review.ReviewAnswer;
import dev.jobdog.backend.resume.review.ScorePart;
import dev.jobdog.backend.resume.review.TargetRoles;
import dev.jobdog.backend.resume.text.ReadabilityCheck;
import dev.jobdog.backend.user.UserEntity;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class ResumeAnalysisService {

    private final ResumeRepository resumeRepository;
    private final ResumeAnalysisRepository analysisRepository;
    private final ResumeTextService resumeTexts;
    private final ResumeReviewer reviewer;

    public ResumeAnalysisService(ResumeRepository resumeRepository,
                                 ResumeAnalysisRepository analysisRepository,
                                 ResumeTextService resumeTexts,
                                 ResumeReviewer reviewer) {
        this.resumeRepository = resumeRepository;
        this.analysisRepository = analysisRepository;
        this.resumeTexts = resumeTexts;
        this.reviewer = reviewer;
    }

    public Optional<ResumeAnalysisEntity> getLatestAnalysis(UUID userId, UUID resumeId) {
        requireOwned(userId, resumeId);
        return analysisRepository.findTopByResume_IdOrderByAnalyzedAtDesc(resumeId);
    }

    public Optional<ResumeAnalysisEntity> getPreviousVersion(UUID userId, UUID resumeId) {
        ResumeEntity resume = requireOwned(userId, resumeId);
        return analysisRepository.findEarlierVersions(userId, resume.getUploadedAt(), ScorePart.RUBRIC_VERSION, PageRequest.of(0, 1))
                .stream().findFirst();
    }

    public ResumeAnalysisEntity analyze(UUID userId, UUID resumeId, String userLevel, String targetRole) {
        ResumeEntity resume = requireOwned(userId, resumeId);
        if (resume.getStatus() != ResumeStatus.PARSED) {
            throw new IllegalArgumentException("This resume is still being read, or could not be read. Check its status and try again.");
        }
        CandidateLevel level = CandidateLevel.from(userLevel);
        String role = TargetRoles.from(targetRole);
        String text = resumeTexts.read(resume);
        UserEntity owner = resume.getUser();

        Review review = reviewer.review(text, level, role, owner.getDisplayName(), owner.getShareName());
        return analysisRepository.save(toEntity(resume, level, role, text, review));
    }

    private ResumeEntity requireOwned(UUID userId, UUID resumeId) {
        return resumeRepository.findOwned(resumeId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Resume not found"));
    }

    private static ResumeAnalysisEntity toEntity(ResumeEntity resume, CandidateLevel level, String role, String text, Review review) {
        ReviewAnswer answer = review.answer();
        List<ReadabilityCheck> checks = ReadabilityCheck.run(text);

        ResumeAnalysisEntity entity = new ResumeAnalysisEntity();
        entity.setResume(resume);
        entity.setUserLevel(level.name());
        entity.setTargetRole(role);
        entity.setRubricVersion(ScorePart.RUBRIC_VERSION);
        entity.setOverallScore(review.overallScore());
        entity.setSectionScores(answer.scores());
        entity.setAtsScore(ReadabilityCheck.score(checks));
        entity.setAtsIssues(checks.stream().filter(check -> !check.passed()).map(ReadabilityCheck::advice).toList());
        entity.setTopEdits(answer.topEdits().stream()
                .filter(edit -> !recommendsSummarySection(edit.edit()))
                .map(edit -> Map.<String, Object>of("edit", edit.edit(), "reason", orEmpty(edit.reason()))).toList());
        entity.setImprovements(answer.topEdits().stream().map(ReviewAnswer.TopEdit::edit)
                .filter(edit -> !recommendsSummarySection(edit)).toList());
        entity.setBulletFeedback(answer.bullets().stream().map(bullet -> Map.<String, Object>of(
                "original", bullet.original(), "score", bullet.score(),
                "issue", orEmpty(bullet.issue()), "improved", bullet.improved())).toList());
        entity.setRecruiterTake(answer.sectionNotes().stream()
                .filter(note -> !recommendsSummarySection(note.comment()))
                .map(note -> Map.<String, Object>of("section", orEmpty(note.section()), "comment", orEmpty(note.comment()), "grade", "",
                        "red_flags", note.redFlags() == null ? List.of() : withoutSummaryAdvice(note.redFlags()))).toList());
        entity.setStrengths(withoutSummaryAdvice(answer.strengths()));
        entity.setSummaryVerdict(withoutSummaryAdvice(answer.verdict()));
        entity.setCharactersRead(review.charactersRead());
        entity.setCharactersTotal(review.charactersTotal());
        entity.setAnalyzedAt(Instant.now());
        return entity;
    }

    private static String orEmpty(String value) {
        return value == null ? "" : value;
    }

    // Summary/objective sections are not wanted in this grader's advice (the prompt says so;
    // this is the backstop for when the model suggests one anyway).
    private static final java.util.regex.Pattern SUMMARY_SECTION = java.util.regex.Pattern.compile(
            "(?i)\\b(professional summary|career summary|summary (statement|section)|"
                    + "objective( statement| section)?|personal statement|profile (statement|section|summary)|"
                    + "add a (brief )?summary)\\b");

    static boolean recommendsSummarySection(String text) {
        return text != null && SUMMARY_SECTION.matcher(text).find();
    }

    /** Drops summary-section advice from a stored list; used when serving analyses saved before the rule existed. */
    public static List<String> withoutSummaryAdvice(List<String> items) {
        if (items == null) return null;
        List<String> kept = new ArrayList<>();
        for (String item : items) {
            if (!recommendsSummarySection(item)) kept.add(item);
        }
        return kept;
    }

    /** Same for a free-text verdict: drops only the sentences that push a summary section. */
    public static String withoutSummaryAdvice(String verdict) {
        if (verdict == null || !recommendsSummarySection(verdict)) return verdict;
        StringBuilder kept = new StringBuilder();
        for (String sentence : verdict.split("(?<=[.!?])\\s+")) {
            if (recommendsSummarySection(sentence)) continue;
            if (kept.length() > 0) kept.append(' ');
            kept.append(sentence);
        }
        return kept.toString();
    }
}
