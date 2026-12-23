package dev.jobdog.backend.resume.review;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ScorePartTest {

    @Test
    void theOverallScoreIsAWeightedAverage() {
        assertThat(ScorePart.overall(Map.of("experience", 80, "impact_language", 60, "projects", 70,
                "skills", 50, "education", 90, "formatting", 40))).isEqualTo(67);
    }

    @Test
    void aMissingPartDoesNotLowerTheScore() {
        Map<String, Integer> scores = Map.of("projects", 80, "impact_language", 80, "skills", 80);
        assertThat(ScorePart.overall(scores)).isEqualTo(80);
        assertThat(ScorePart.explain(scores)).filteredOn(part -> part.key().equals("experience"))
                .singleElement().satisfies(part -> assertThat(part.sharePercent()).isZero());
        assertThat(ScorePart.explain(scores).stream().mapToInt(ScorePart.Weighted::sharePercent).sum()).isBetween(99, 101);
    }

    @Test
    void nothingScoredIsAnError() {
        assertThatThrownBy(() -> ScorePart.overall(Map.of())).isInstanceOf(IllegalArgumentException.class);
    }
}
