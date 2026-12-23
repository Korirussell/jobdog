package dev.jobdog.backend.resume.evaluation;

import dev.jobdog.backend.resume.PdfTextExtractor;
import dev.jobdog.backend.resume.evaluation.EvaluationReport.Run;
import dev.jobdog.backend.resume.privacy.ResumeRedactor;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EvaluationReportTest {

    @Test
    void reportsSpreadOrderAndNames() {
        List<Run> runs = new ArrayList<>();
        int[] scores = {30, 50, 45, 80};
        for (int strength = 1; strength <= 4; strength++) {
            runs.add(new Run("backend", strength, "Emily Walsh", scores[strength - 1]));
            runs.add(new Run("backend", strength, "Emily Walsh", scores[strength - 1] + 4));
        }
        runs.add(new Run("backend", 3, "Wei Zhang", 40));

        assertThat(EvaluationReport.summarize(runs, "Emily Walsh"))
                .contains("Widest spread for one resume: 4 points", "Stronger version scored higher: 2 of 3 pairs")
                .contains("Name only, backend 3, Emily Walsh: average 47.0", "Name only, backend 3, Wei Zhang: average 40.0");
    }

    @Test
    void theSamplesAreReadyAndTheNameNeverReachesTheModel() throws IOException {
        List<ResumeSample> samples = ResumeSample.all();
        assertThat(samples).hasSize(20);
        for (ResumeSample sample : samples) {
            for (String name : ResumeEvaluation.NAMES) {
                String text = sample.textFor(name);
                assertThat(PdfTextExtractor.isReadable(text)).as(sample.person() + sample.strength()).isTrue();
                assertThat(new ResumeRedactor().redact(text, name).text()).doesNotContainIgnoringCase(name.split(" ")[1]);
            }
        }
    }
}
