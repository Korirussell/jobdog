package dev.jobdog.backend.resume.review;

public final class ReviewAnswers {

    private ReviewAnswers() {
    }

    public static String valid(String bullet, String rewrite) {
        return """
                {"scores":{"experience":null,"projects":70,"impact_language":50,"skills":60,"education":80,"formatting":70},
                 "top_edits":[{"edit":"Say who used the scheduler","reason":"It shows impact"},{"edit":"b","reason":"b"},
                              {"edit":"c","reason":"c"},{"edit":"d","reason":"d"}],
                 "bullet_feedback":[{"original":"%s","score":50,"issue":"No result","improved":"%s"}],
                 "section_notes":[{"section":"Projects","comment":"Solid work by [NAME_4]","red_flags":["Dates are missing"]}],
                 "strengths":["Real users"],"summary_verdict":"A clear start."}
                """.formatted(bullet, rewrite);
    }

    public static String valid() {
        return valid("Built a scheduler used by 40 teams", "Built a scheduler used by 40 teams [which ones?]");
    }
}
