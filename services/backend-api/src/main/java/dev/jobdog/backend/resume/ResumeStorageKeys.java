package dev.jobdog.backend.resume;

import java.util.UUID;

public final class ResumeStorageKeys {

    static final String NOT_STORED_PREFIX = "local-fallback/";

    private ResumeStorageKeys() {
    }

    public static String folderOf(UUID userId) {
        return "resumes/" + userId + "/";
    }

    public static boolean isStored(String key) {
        return key != null && !key.startsWith(NOT_STORED_PREFIX);
    }
}
