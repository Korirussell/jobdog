package dev.jobdog.backend.job;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JobRolesTest {

    @Test
    void theOldFrontendKeepsTheViewItHad() {
        assertThat(JobRoles.resolve(null, null)).containsExactly("SOFTWARE", "DATA_ML", "SECURITY", "IT");
        assertThat(JobRoles.resolve(null, true)).containsExactly("SOFTWARE", "DATA_ML", "SECURITY", "IT");
        assertThat(JobRoles.resolve(null, false)).isEmpty();
    }

    @Test
    void requestedRolesAreUsedExactly() {
        assertThat(JobRoles.resolve("SOFTWARE", null)).containsExactly("SOFTWARE");
        assertThat(JobRoles.resolve("software, DATA_ML,software", false)).containsExactly("SOFTWARE", "DATA_ML");
        assertThat(JobRoles.resolve("all", true)).isEmpty();
    }

    @Test
    void unknownRolesNeverWidenTheResults() {
        assertThat(JobRoles.resolve("WIZARD", null)).isNotEmpty().doesNotContain("WIZARD", "SALES");
    }
}
