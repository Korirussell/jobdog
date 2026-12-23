package dev.jobdog.backend.resume.review;

import java.util.Set;

public final class TargetRoles {

    private static final Set<String> KNOWN = Set.of(
            "Software Engineer",
            "Frontend Engineer",
            "Backend Engineer",
            "Full Stack Engineer",
            "Mobile Engineer (iOS)",
            "Mobile Engineer (Android)",
            "Embedded Systems Engineer",
            "Systems Engineer",
            "Infrastructure / DevOps",
            "Site Reliability Engineer",
            "Security Engineer",
            "Compiler / PL Engineer",
            "Machine Learning Engineer",
            "AI / LLM Engineer",
            "Data Scientist",
            "Data Engineer",
            "Research Scientist",
            "Product Manager",
            "Product Designer / UX",
            "UX Researcher",
            "Quantitative Analyst",
            "Software Engineer (Fintech)",
            "Technical Program Manager",
            "Solutions Engineer",
            "Developer Advocate");

    private TargetRoles() {
    }

    public static String from(String value) {
        if (value == null || !KNOWN.contains(value.trim())) {
            throw new IllegalArgumentException("Choose a target role from the list.");
        }
        return value.trim();
    }
}
