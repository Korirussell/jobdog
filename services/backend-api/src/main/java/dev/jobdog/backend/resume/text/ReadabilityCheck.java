package dev.jobdog.backend.resume.text;

import java.util.List;
import java.util.regex.Pattern;

public record ReadabilityCheck(String label, boolean passed, String advice) {

    private static final Pattern EMAIL = Pattern.compile("[\\p{L}0-9._%+-]+@[\\p{L}0-9.-]+\\.\\p{L}{2,}");
    private static final Pattern YEAR = Pattern.compile("\\b(?:19|20)\\d{2}\\b");
    private static final Pattern UNREADABLE = Pattern.compile("[\\uFFFD\\uE000-\\uF8FF]");
    private static final int LONGEST_AVERAGE_WORD = 12;

    public static List<ReadabilityCheck> run(String text) {
        String[] words = text.strip().split("\\s+");
        double averageWord = (double) text.replaceAll("\\s+", "").length() / words.length;
        long unreadable = UNREADABLE.matcher(text).results().count();
        return List.of(
                new ReadabilityCheck("Email address found", EMAIL.matcher(text).find(),
                        "We could not find an email address in the text. Type it as text, not inside an image or icon."),
                new ReadabilityCheck("Education heading found", heading(text, "education|academics"),
                        "We could not find an Education heading on its own line."),
                new ReadabilityCheck("Experience or Projects heading found",
                        heading(text, "(?:\\w+ )?(?:experience|employment)|work history|(?:\\w+ )?projects"),
                        "We could not find an Experience or Projects heading on its own line."),
                new ReadabilityCheck("Skills heading found", heading(text, "(?:\\w+ )?skills(?: .*)?|technologies"),
                        "We could not find a Skills heading."),
                new ReadabilityCheck("Dates found", YEAR.matcher(text).find(),
                        "We could not find any years, such as 2027. Write dates as text."),
                new ReadabilityCheck("Spaces between words kept", averageWord <= LONGEST_AVERAGE_WORD,
                        "Words run together in the text. Export the PDF again from your editor."),
                new ReadabilityCheck("No unreadable characters", unreadable * 200 <= text.length(),
                        "Some characters came out unreadable. Use a common font and export the PDF again."));
    }

    public static int score(List<ReadabilityCheck> checks) {
        return (int) Math.round(100.0 * checks.stream().filter(ReadabilityCheck::passed).count() / checks.size());
    }

    private static boolean heading(String text, String names) {
        return Pattern.compile("(?im)^\\W*(?:" + names + ")\\W*$|^\\W*(?:" + names + ")\\s*[:|]").matcher(text).find();
    }
}
