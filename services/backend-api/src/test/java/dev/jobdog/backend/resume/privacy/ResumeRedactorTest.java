package dev.jobdog.backend.resume.privacy;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ResumeRedactorTest {

    private static final String RESUME = """
            Jordan Avery Lee
            jordan.lee@crimson.ua.edu | (205) 555-0142 | linkedin.com/in/jordanlee | jordanlee.dev
            1200 W Colonial Dr Apt 4B, Orlando, FL 32804
            EDUCATION
            The University of Alabama, Tuscaloosa, AL
            EXPERIENCE
            Built Node.js and ASP.NET services for 1,200,000 users, see https://github.com/jordanlee/thing
            Jordan Lee led the launch
            """;

    private final ResumeRedactor redactor = new ResumeRedactor();

    @Test
    void removesContactDetailsAndNames() {
        String text = redactor.redact(RESUME, "Jordan Lee").text();
        assertThat(text).doesNotContainIgnoringCase("jordan").doesNotContain("555-0142")
                .doesNotContain("linkedin.com").doesNotContain("Colonial").doesNotContain("32804");
    }

    @Test
    void keepsTheContentThatIsJudged() {
        assertThat(redactor.redact(RESUME, "Jordan Lee").text())
                .contains("Node.js").contains("ASP.NET").contains("1,200,000 users").contains("The University of Alabama");
    }

    @Test
    void restoresDetailsIntoJsonSafely() {
        RedactedResume redacted = redactor.redact("Ann \"AJ\" Lee\nann@example.com", "Ann \"AJ\" Lee");
        String token = redacted.originals().entrySet().stream()
                .filter(entry -> entry.getValue().contains("AJ")).findFirst().orElseThrow().getKey();
        assertThat(redacted.restoreIntoJson("{\"name\":\"" + token + "\"}")).isEqualTo("{\"name\":\"Ann \\\"AJ\\\" Lee\"}");
    }

    @Test
    void acceptsMissingText() {
        assertThat(redactor.redact(null, (String) null).text()).isEmpty();
    }
}
