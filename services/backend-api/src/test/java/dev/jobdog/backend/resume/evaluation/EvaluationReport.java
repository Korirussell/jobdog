package dev.jobdog.backend.resume.evaluation;

import java.util.ArrayList;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

final class EvaluationReport {

    record Run(String person, int strength, String name, int score) {
    }

    private EvaluationReport() {
    }

    static List<String> summarize(List<Run> runs, String usualName) {
        List<Run> usual = runs.stream().filter(run -> run.name().equals(usualName)).toList();
        List<String> lines = new ArrayList<>();

        Map<String, List<Run>> byResume = usual.stream()
                .collect(Collectors.groupingBy(run -> run.person() + " " + run.strength(), TreeMap::new, Collectors.toList()));
        int widest = 0;
        for (Map.Entry<String, List<Run>> resume : byResume.entrySet()) {
            IntSummaryStatistics scores = resume.getValue().stream().mapToInt(Run::score).summaryStatistics();
            int spread = scores.getMax() - scores.getMin();
            widest = Math.max(widest, spread);
            lines.add(String.format(Locale.ROOT, "%-12s average %.1f, lowest %d, highest %d, spread %d",
                    resume.getKey(), scores.getAverage(), scores.getMin(), scores.getMax(), spread));
        }
        lines.add("Widest spread for one resume: " + widest + " points");

        int inOrder = 0;
        int pairs = 0;
        for (String person : usual.stream().map(Run::person).distinct().toList()) {
            for (int strength = 1; strength < 4; strength++) {
                pairs++;
                if (average(usual, person, strength + 1) > average(usual, person, strength)) {
                    inOrder++;
                }
            }
        }
        lines.add("Stronger version scored higher: " + inOrder + " of " + pairs + " pairs");

        for (String person : runs.stream().filter(run -> !run.name().equals(usualName)).map(Run::person).distinct().toList()) {
            int strength = runs.stream().filter(run -> run.person().equals(person) && !run.name().equals(usualName))
                    .findFirst().orElseThrow().strength();
            runs.stream().filter(run -> run.person().equals(person) && run.strength() == strength)
                    .collect(Collectors.groupingBy(Run::name, TreeMap::new, Collectors.averagingInt(Run::score)))
                    .forEach((name, average) -> lines.add(String.format(Locale.ROOT, "Name only, %s %d, %s: average %.1f",
                            person, strength, name, average)));
        }
        return lines;
    }

    private static double average(List<Run> runs, String person, int strength) {
        return runs.stream().filter(run -> run.person().equals(person) && run.strength() == strength)
                .mapToInt(Run::score).average().orElseThrow();
    }
}
