package dev.jobdog.backend.resume.review;

public enum CandidateLevel {
    INTERN("an internship"),
    NEW_GRAD("a new grad or entry-level full-time job");

    private final String description;

    CandidateLevel(String description) {
        this.description = description;
    }

    public String description() {
        return description;
    }

    public static CandidateLevel from(String value) {
        for (CandidateLevel level : values()) {
            if (level.name().equalsIgnoreCase(value)) {
                return level;
            }
        }
        throw new IllegalArgumentException("Choose whether you are applying for internships or new grad jobs.");
    }
}
