package dev.jobdog.backend.resume;

import dev.jobdog.backend.auth.CurrentUser;
import dev.jobdog.backend.ratelimit.RateLimiter;
import dev.jobdog.backend.ratelimit.RateLimits;
import dev.jobdog.backend.resume.review.ScorePart;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/resume-analysis")
public class ResumeAnalysisController {

    private final ResumeAnalysisService analysisService;
    private final CurrentUser currentUser;
    private final RateLimiter rateLimiter;
    private final RateLimits limits;

    public ResumeAnalysisController(ResumeAnalysisService analysisService,
                                    CurrentUser currentUser,
                                    RateLimiter rateLimiter,
                                    RateLimits limits) {
        this.analysisService = analysisService;
        this.currentUser = currentUser;
        this.rateLimiter = rateLimiter;
        this.limits = limits;
    }

    /** Returns the latest cached analysis for a resume, or 204 if none exists yet. */
    @GetMapping("/{resumeId}")
    public ResponseEntity<Map<String, Object>> getAnalysis(@PathVariable UUID resumeId) {
        return analysisService.getLatestAnalysis(currentUser.require().userId(), resumeId)
                .map(analysis -> ResponseEntity.ok(toAnalysisMap(analysis)))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/{resumeId}/previous")
    public ResponseEntity<PreviousVersion> getPreviousVersion(@PathVariable UUID resumeId) {
        return analysisService.getPreviousVersion(currentUser.require().userId(), resumeId)
                .map(analysis -> ResponseEntity.ok(PreviousVersion.of(analysis)))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    /** Triggers a fresh deep analysis. */
    @PostMapping
    public ResponseEntity<Map<String, Object>> analyze(@RequestBody AnalyzeRequest req) {
        UUID userId = currentUser.require().userId();
        rateLimiter.require(limits.analyses(), userId);
        ResumeAnalysisEntity entity = analysisService.analyze(
                userId,
                req.resumeId(),
                req.userLevel(),
                req.targetRole()
        );
        return ResponseEntity.ok(toAnalysisMap(entity));
    }

    private Map<String, Object> toAnalysisMap(ResumeAnalysisEntity e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("analysisId", e.getId());
        m.put("resumeId", e.getResume().getId());
        m.put("userLevel", e.getUserLevel());
        m.put("targetRole", e.getTargetRole());
        m.put("overallScore", e.getOverallScore());
        m.put("atsScore", e.getAtsScore());
        m.put("atsIssues", ResumeAnalysisService.withoutSummaryAdvice(e.getAtsIssues()));
        m.put("sectionScores", e.getSectionScores());
        m.put("currentRubric", e.getRubricVersion() == ScorePart.RUBRIC_VERSION);
        m.put("scoreLow", Math.max(0, e.getOverallScore() - ScorePart.UNCERTAINTY));
        m.put("scoreHigh", Math.min(100, e.getOverallScore() + ScorePart.UNCERTAINTY));
        m.put("scoreParts", ScorePart.explain(e.getSectionScores()));
        m.put("topEdits", e.getTopEdits());
        m.put("charactersRead", e.getCharactersRead());
        m.put("charactersTotal", e.getCharactersTotal());
        m.put("bulletFeedback", e.getBulletFeedback());
        m.put("strengths", ResumeAnalysisService.withoutSummaryAdvice(e.getStrengths()));
        m.put("improvements", ResumeAnalysisService.withoutSummaryAdvice(e.getImprovements()));
        m.put("summaryVerdict", ResumeAnalysisService.withoutSummaryAdvice(e.getSummaryVerdict()));
        m.put("atsParsedSections", e.getAtsParsedSections());
        m.put("recruiterTake", e.getRecruiterTake());
        m.put("analyzedAt", e.getAnalyzedAt());
        return m;
    }

    record PreviousVersion(String resumeName, Instant analyzedAt, String userLevel, String targetRole,
                           int overallScore, Map<String, Integer> sectionScores) {
        static PreviousVersion of(ResumeAnalysisEntity analysis) {
            return new PreviousVersion(analysis.getResume().getOriginalFilename(), analysis.getAnalyzedAt(), analysis.getUserLevel(),
                    analysis.getTargetRole(), analysis.getOverallScore(), analysis.getSectionScores());
        }
    }

    record AnalyzeRequest(UUID resumeId, String userLevel, String targetRole) {}
}
