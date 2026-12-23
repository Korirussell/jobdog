package dev.jobdog.backend.resume.text;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReadabilityCheckTest {

    @Test
    void anOrdinaryResumePasses() {
        List<ReadabilityCheck> checks = ReadabilityCheck.run("""
                Jordan Lee
                jordan@example.com
                EDUCATION
                University of Alabama, May 2027
                Work Experience
                Built things for people
                Technical Skills: Java, Go
                """);
        assertThat(checks).allMatch(ReadabilityCheck::passed);
        assertThat(ReadabilityCheck.score(checks)).isEqualTo(100);
    }

    @Test
    void problemsAreNamed() {
        List<ReadabilityCheck> checks = ReadabilityCheck.run("JordanLeeBuiltThingsForPeopleAndShippedThemEverywhere \uE000\uE000\uE000");
        assertThat(checks).noneMatch(ReadabilityCheck::passed);
        assertThat(ReadabilityCheck.score(checks)).isZero();
    }
}
