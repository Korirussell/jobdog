package dev.jobdog.backend.resume.privacy;

import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@Component
public class ResumeRedactor {

    private static final int HEADER_LINES = 6;

    private static final Pattern INVISIBLE = Pattern.compile("[\\p{Cc}\\p{Cf}&&[^\\n\\t]]");
    private static final Pattern EMAIL = Pattern.compile("[\\p{L}0-9._%+-]+\\s?@\\s?[\\p{L}0-9.-]+\\.\\p{L}{2,}");
    private static final Pattern LINK = Pattern.compile(
            "(?i)\\b(?:https?://|www\\.)[^\\s|,;<>()]+"
                    + "|\\b(?:linkedin|github|gitlab|behance|dribbble|medium|devpost|leetcode|x|twitter)\\.(?:com|net|io)/[^\\s|,;<>()]+"
                    + "|\\b[a-z0-9-]+\\.github\\.io\\b[^\\s|,;<>()]*");
    private static final Pattern BARE_DOMAIN = Pattern.compile(
            "(?i)\\b[a-z0-9][a-z0-9-]*(?:\\.[a-z0-9-]+)*\\.(?:com|dev|me|io|org|net|edu|app|tech|xyz|co|ai|site|page)\\b(?:/[^\\s|,;<>()]*)?");
    private static final Pattern PHONE = Pattern.compile(
            "(?<![\\w.])(?:\\+\\d{1,3}[\\s.-]?)?(?:\\(\\d{2,4}\\)|\\d{2,4})[\\s.-]\\d{3,4}[\\s.-]\\d{3,4}(?![\\w])"
                    + "|(?<![\\w.])\\+?\\d{10,14}(?![\\w])");
    private static final Pattern STREET = Pattern.compile(
            "(?i)\\b\\d{1,6}\\s+(?:[\\p{L}0-9.'-]+\\s+){1,5}(?:street|st|avenue|ave|road|rd|boulevard|blvd|drive|dr|lane|ln|court|ct|way|place|pl|circle|cir|terrace|ter|parkway|pkwy|highway|hwy)\\b\\.?"
                    + "(?:,?\\s*(?:apt|apartment|unit|suite|ste|#)\\.?\\s*[\\w-]+)?"
                    + "(?:,?\\s+\\p{Lu}[\\p{L}. '-]+,?\\s+[A-Za-z]{2}\\s+\\d{5}(?:-\\d{4})?)?");
    private static final Pattern CITY_WITH_ZIP = Pattern.compile(
            "\\p{Lu}[\\p{L}.'-]+(?: \\p{Lu}[\\p{L}.'-]+)*,?\\s+[A-Z]{2}\\s+\\d{5}(?:-\\d{4})?\\b");
    private static final Pattern HEADER_CITY = Pattern.compile(
            "\\p{Lu}[\\p{L}.'-]+(?: \\p{Lu}[\\p{L}.'-]+){0,2},\\s*(?:[A-Z]{2}\\b|\\p{Lu}\\p{L}+)");
    private static final Pattern NAME = Pattern.compile(
            "\\p{Lu}[\\p{L}.'’-]*(?:\\s+(?:\\p{Lu}[\\p{L}.'’-]*|de|da|del|van|von|der|bin|al)){1,4}");
    private static final Pattern NOT_A_NAME = Pattern.compile(
            "(?i).*\\b(resume|curriculum|vitae|education|experience|projects?|skills|summary|objective|engineer|developer|student|university|college|intern|software|computer|science)\\b.*");
    private static final Pattern PLACEHOLDER = Pattern.compile("\\[(?:NAME|EMAIL|LINK|PHONE|ADDRESS)_\\d+]");

    public RedactedResume redact(String resumeText, String... knownNames) {
        Redaction redaction = new Redaction(INVISIBLE.matcher(Objects.toString(resumeText, "")).replaceAll(" "));

        redaction.replaceAll(EMAIL, "EMAIL");
        redaction.replaceAll(LINK, "LINK");
        redaction.replaceAll(PHONE, "PHONE");
        redaction.replaceAll(STREET, "ADDRESS");
        redaction.replaceAll(CITY_WITH_ZIP, "ADDRESS");

        Stream.concat(findHeaderName(redaction.text).stream(), Arrays.stream(knownNames))
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(name -> name.contains(" "))
                .distinct()
                .forEach(name -> redaction.replaceAll(nameOccurrences(name), "NAME"));

        redaction.replaceInHeader(BARE_DOMAIN, "LINK");
        redaction.replaceInHeader(HEADER_CITY, "ADDRESS");
        return new RedactedResume(redaction.text, redaction.originals);
    }

    private static Optional<String> findHeaderName(String text) {
        List<String> header = text.lines().map(String::strip).filter(line -> !line.isBlank()).limit(3).toList();
        for (String line : header) {
            String candidate = PLACEHOLDER.matcher(line).replaceAll("|").split("[|•·,]", 2)[0].strip();
            if (NAME.matcher(candidate).matches() && !NOT_A_NAME.matcher(candidate).matches()) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }

    private static Pattern nameOccurrences(String name) {
        String spaced = Arrays.stream(name.split("\\s+")).map(Pattern::quote)
                .reduce((left, right) -> left + "\\s+" + right).orElseThrow();
        return Pattern.compile("(?<!\\p{L})" + spaced + "(?!\\p{L})", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }

    private static final class Redaction {

        private final Map<String, String> originals = new LinkedHashMap<>();
        private String text;

        private Redaction(String text) {
            this.text = text;
        }

        private void replaceAll(Pattern pattern, String kind) {
            text = pattern.matcher(text).replaceAll(match -> Matcher.quoteReplacement(placeholderFor(match.group(), kind)));
        }

        private void replaceInHeader(Pattern pattern, String kind) {
            String[] lines = text.split("\n", -1);
            int seen = 0;
            for (int i = 0; i < lines.length && seen < HEADER_LINES; i++) {
                if (lines[i].isBlank()) {
                    continue;
                }
                if (NOT_A_NAME.matcher(lines[i]).matches()) {
                    break;
                }
                seen++;
                lines[i] = pattern.matcher(lines[i])
                        .replaceAll(match -> Matcher.quoteReplacement(placeholderFor(match.group(), kind)));
            }
            text = String.join("\n", lines);
        }

        private String placeholderFor(String original, String kind) {
            for (Map.Entry<String, String> entry : originals.entrySet()) {
                if (entry.getValue().equalsIgnoreCase(original)) {
                    return entry.getKey();
                }
            }
            String placeholder = "[" + kind + "_" + (originals.size() + 1) + "]";
            originals.put(placeholder, original);
            return placeholder;
        }
    }
}
