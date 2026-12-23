package dev.jobdog.backend.resume.privacy;

import com.fasterxml.jackson.core.io.JsonStringEncoder;

import java.util.Map;

public record RedactedResume(String text, Map<String, String> originals) {

    public String restoreIntoJson(String json) {
        String restored = json;
        for (Map.Entry<String, String> entry : originals.entrySet()) {
            String escaped = new String(JsonStringEncoder.getInstance().quoteAsString(entry.getValue()));
            restored = restored.replace(entry.getKey(), escaped);
        }
        return restored;
    }
}
