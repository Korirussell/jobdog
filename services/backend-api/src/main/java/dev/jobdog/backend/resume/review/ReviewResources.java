package dev.jobdog.backend.resume.review;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

final class ReviewResources {

    private ReviewResources() {
    }

    static String read(String name) {
        try (InputStream file = ReviewResources.class.getResourceAsStream("/resume-review/" + name)) {
            return new String(file.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
