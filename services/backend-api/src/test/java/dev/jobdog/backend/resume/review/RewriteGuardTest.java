package dev.jobdog.backend.resume.review;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RewriteGuardTest {

    private static final String RESUME = """
            PROJECTS
            • Built a chat app with React and Redis
            • Cut page load time by 40% for 1,200 users
            SKILLS
            Python, Docker
            """;

    @Test
    void inventedNumbersBecomeAQuestion() {
        assertThat(RewriteGuard.safeRewrite("Built a chat app with React and Redis",
                "Launched a React and Redis chat app used by 500+ students, cutting latency by 35%", RESUME))
                .contains("Launched a React and Redis chat app used by [your number?] students, cutting latency by [your number?]");
    }

    @Test
    void numbersTheBulletStatesAreKept() {
        assertThat(RewriteGuard.safeRewrite("Cut page load time by 40% for 1,200 users",
                "Reduced load time 40% for 1200 users [how did you measure it?]", RESUME))
                .contains("Reduced load time 40% for 1200 users [how did you measure it?]");
    }

    @Test
    void rewritesWithAToolTheBulletDoesNotNameAreDropped() {
        assertThat(RewriteGuard.safeRewrite("Built a chat app with React and Redis",
                "Built and deployed a chat app with React, Redis and Kubernetes", RESUME)).isEmpty();
        assertThat(RewriteGuard.safeRewrite("Built a chat app with React and Redis",
                "Built a Docker-based chat app with React and Redis", RESUME)).isEmpty();
    }

    @Test
    void amountsWrittenAsWordsAreDropped() {
        assertThat(RewriteGuard.safeRewrite("Built a chat app with React and Redis",
                "Built a React and Redis chat app that doubled engagement for thousands", RESUME)).isEmpty();
    }

    @Test
    void bulletsThatAreNotInTheResumeAreDropped() {
        assertThat(RewriteGuard.safeRewrite("Led a team of engineers", "Guided a team of engineers", RESUME)).isEmpty();
    }

    @Test
    void placeholdersAreNotCountedAsClaims() {
        assertThat(RewriteGuard.safeRewrite("Built a chat app with React and Redis",
                "Built a React and Redis chat app for [how many users, e.g. 100?]", RESUME))
                .contains("Built a React and Redis chat app for [how many users, e.g. 100?]");
    }
}
