package dev.jobdog.backend.resume.review;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public record ReviewAnswer(
        Map<String, Integer> scores,
        @JsonProperty("top_edits") List<TopEdit> topEdits,
        @JsonProperty("bullet_feedback") List<Bullet> bullets,
        @JsonProperty("section_notes") List<SectionNote> sectionNotes,
        List<String> strengths,
        @JsonProperty("summary_verdict") String verdict
) {

    private static final int FEWEST_SCORED_PARTS = 3;

    public record TopEdit(String edit, String reason) {
    }

    public record Bullet(String original, Integer score, String issue, String improved) {
    }

    public record SectionNote(String section, String comment, @JsonProperty("red_flags") List<String> redFlags) {
    }

    public ReviewAnswer {
        require(Stream.of(scores, topEdits, bullets, sectionNotes, strengths, verdict).allMatch(field -> field != null),
                "a field is missing");
        Map<String, Integer> known = new LinkedHashMap<>();
        for (ScorePart part : ScorePart.values()) {
            require(scores.containsKey(part.key()), "a score is missing");
            Integer score = scores.get(part.key());
            if (score != null) {
                require(score >= 0 && score <= 100, "a score is out of range");
                known.put(part.key(), score);
            }
        }
        scores = known;
        require(known.size() >= FEWEST_SCORED_PARTS, "too few parts were scored");
        require(!topEdits.isEmpty() && topEdits.stream().noneMatch(edit -> isBlank(edit.edit())), "no edits were given");
        require(bullets.stream().allMatch(bullet -> bullet.score() != null && bullet.score() >= 0 && bullet.score() <= 100),
                "a bullet score is out of range");
        require(!isBlank(verdict), "the verdict is empty");
        topEdits = topEdits.stream().limit(3).toList();
    }

    public ReviewAnswer withBullets(List<Bullet> replacement) {
        Map<String, Integer> everyPart = new LinkedHashMap<>();
        for (ScorePart part : ScorePart.values()) {
            everyPart.put(part.key(), scores.get(part.key()));
        }
        return new ReviewAnswer(everyPart, topEdits, replacement, sectionNotes, strengths, verdict);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static void require(boolean condition, String problem) {
        if (!condition) {
            throw new IllegalArgumentException("Unusable review: " + problem);
        }
    }
}
