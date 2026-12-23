package dev.jobdog.backend.resume.review;

import java.util.HashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class RewriteGuard {

    private static final String ASK_FOR_NUMBER = "[your number?]";

    private static final Pattern QUESTION = Pattern.compile("\\[[^\\[\\]]*]");
    private static final Pattern NUMBER = Pattern.compile(
            "(?<![\\p{L}\\d])[$€£]?\\d[\\d,]*(?:\\.\\d+)?\\s?(?:%|\\+|x\\b|[kKmMbB]\\b\\+?)*");
    private static final Pattern QUANTITY_WORD = Pattern.compile(
            "(?i)\\b(?:two|three|four|five|six|seven|eight|nine|ten|dozens?|hundreds?|thousands?|millions?|doubled|tripled|quadrupled|halved)\\b");
    private static final Pattern TOOL = Pattern.compile("(?i)(?<![\\w+#])(?:"
            + "java|javascript|typescript|python|c\\+\\+|c#|golang|rust|ruby|kotlin|swift|scala|php|sql|html|css|"
            + "react|angular|vue|next\\.?js|node\\.?js|express|django|flask|fastapi|spring(?: boot)?|rails|\\.net|"
            + "aws|azure|gcp|google cloud|firebase|supabase|docker|kubernetes|terraform|ansible|jenkins|github actions|"
            + "postgres(?:ql)?|mysql|mongodb|redis|dynamodb|elasticsearch|kafka|rabbitmq|spark|hadoop|airflow|snowflake|"
            + "tensorflow|pytorch|keras|scikit-learn|pandas|numpy|opencv|langchain|graphql|grpc|linux|git|selenium|jest|pytest|junit|"
            + "tableau|power bi|figma|jira|agile|scrum|ci/cd|machine learning|deep learning|microservices?"
            + ")(?![\\w+#])");

    private RewriteGuard() {
    }

    public static Optional<String> safeRewrite(String original, String rewrite, String resumeText) {
        if (rewrite == null || rewrite.isBlank() || !containsText(resumeText, original)) {
            return Optional.empty();
        }
        String claims = QUESTION.matcher(rewrite).replaceAll(" ");
        Set<String> known = matches(TOOL, original);
        if (!known.containsAll(matches(TOOL, claims))) {
            return Optional.empty();
        }
        if (!matches(QUANTITY_WORD, original).containsAll(matches(QUANTITY_WORD, claims))) {
            return Optional.empty();
        }
        return Optional.of(askForUnknownNumbers(original, rewrite));
    }

    public static boolean containsText(String resumeText, String excerpt) {
        String wanted = letters(excerpt);
        return !wanted.isEmpty() && letters(resumeText).contains(wanted);
    }

    private static String askForUnknownNumbers(String original, String rewrite) {
        Set<String> stated = matches(NUMBER, original);
        StringBuilder safe = new StringBuilder();
        Matcher questions = QUESTION.matcher(rewrite);
        int from = 0;
        while (questions.find()) {
            safe.append(withoutUnknown(rewrite.substring(from, questions.start()), stated)).append(questions.group());
            from = questions.end();
        }
        return safe.append(withoutUnknown(rewrite.substring(from), stated)).toString();
    }

    private static String withoutUnknown(String text, Set<String> stated) {
        return NUMBER.matcher(text).replaceAll(match -> {
            String value = match.group();
            String trailing = value.substring(value.stripTrailing().length());
            return Matcher.quoteReplacement(stated.contains(key(match)) ? value : ASK_FOR_NUMBER + trailing);
        });
    }

    private static Set<String> matches(Pattern pattern, String text) {
        Set<String> found = new HashSet<>();
        pattern.matcher(text).results().map(RewriteGuard::key).forEach(found::add);
        return found;
    }

    private static String key(MatchResult match) {
        return match.group().toLowerCase(Locale.ROOT).replaceAll("[\\s,]", "");
    }

    private static String letters(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", "");
    }
}
