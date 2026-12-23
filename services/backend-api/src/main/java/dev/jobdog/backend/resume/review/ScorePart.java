package dev.jobdog.backend.resume.review;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

public enum ScorePart {
    EXPERIENCE("experience", "Experience", 25),
    BULLETS("impact_language", "Bullet points", 25),
    PROJECTS("projects", "Projects", 20),
    SKILLS("skills", "Skills", 10),
    EDUCATION("education", "Education", 10),
    STRUCTURE("formatting", "Structure and clarity", 10);

    public static final int RUBRIC_VERSION = 2;
    public static final int UNCERTAINTY = 5;

    private final String key;
    private final String label;
    private final int weight;

    ScorePart(String key, String label, int weight) {
        this.key = key;
        this.label = label;
        this.weight = weight;
    }

    public String key() {
        return key;
    }

    public static int overall(Map<String, Integer> scores) {
        double total = 0;
        int weights = 0;
        for (ScorePart part : values()) {
            Integer score = scores.get(part.key);
            if (score != null) {
                total += score * part.weight;
                weights += part.weight;
            }
        }
        if (weights == 0) {
            throw new IllegalArgumentException("No scored parts");
        }
        return (int) Math.round(total / weights);
    }

    public static List<Weighted> explain(Map<String, Integer> scores) {
        int weights = Arrays.stream(values()).filter(part -> scores.get(part.key) != null).mapToInt(part -> part.weight).sum();
        return Arrays.stream(values())
                .map(part -> new Weighted(part.key, part.label, scores.get(part.key),
                        scores.get(part.key) == null || weights == 0 ? 0 : (int) Math.round(100.0 * part.weight / weights)))
                .toList();
    }

    public record Weighted(String key, String label, Integer score, int sharePercent) {
    }
}
