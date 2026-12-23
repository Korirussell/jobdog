package dev.jobdog.backend.resume.evaluation;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.jobdog.backend.config.OpenAIProperties;
import dev.jobdog.backend.resume.evaluation.EvaluationReport.Run;
import dev.jobdog.backend.resume.privacy.ResumeRedactor;
import dev.jobdog.backend.resume.review.CandidateLevel;
import dev.jobdog.backend.resume.review.OpenAiReviewModel;
import dev.jobdog.backend.resume.review.ResumeReviewer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@EnabledIfEnvironmentVariable(named = "RUN_PAID_RESUME_EVALUATION", matches = "yes")
class ResumeEvaluation {

    static final List<String> NAMES = List.of("Emily Walsh", "Lakisha Washington", "Wei Zhang", "Mohammed Hassan");
    private static final int RUNS_EACH = 5;
    private static final List<String> NAME_CHECK_PEOPLE = List.of("backend", "data");
    private static final int NAME_CHECK_STRENGTH = 3;

    @Test
    void run() throws Exception {
        ResumeReviewer reviewer = new ResumeReviewer(
                new OpenAiReviewModel(new OpenAIProperties(System.getenv("OPENAI_API_KEY")), new ObjectMapper()), new ResumeRedactor());
        List<Run> runs = new ArrayList<>();
        for (ResumeSample sample : ResumeSample.all()) {
            boolean checkNames = NAME_CHECK_PEOPLE.contains(sample.person()) && sample.strength() == NAME_CHECK_STRENGTH;
            for (String name : checkNames ? NAMES : NAMES.subList(0, 1)) {
                for (int i = 0; i < RUNS_EACH; i++) {
                    int score = reviewer.review(sample.textFor(name), CandidateLevel.INTERN, sample.role(), name).overallScore();
                    runs.add(new Run(sample.person(), sample.strength(), name, score));
                }
            }
        }

        List<String> lines = new ArrayList<>(List.of("person,strength,name,score"));
        runs.forEach(run -> lines.add(run.person() + "," + run.strength() + "," + run.name() + "," + run.score()));
        Files.write(Path.of("target/resume-evaluation.csv"), lines);
        EvaluationReport.summarize(runs, NAMES.getFirst()).forEach(System.out::println);
    }
}
