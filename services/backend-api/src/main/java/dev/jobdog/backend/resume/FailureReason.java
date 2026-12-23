package dev.jobdog.backend.resume;

public enum FailureReason {
    NO_TEXT("We could not read any text in this PDF. It may be a scan or an image. Export it from your editor as a PDF with real text, then upload it again."),
    INTERRUPTED("Something went wrong on our side while reading this resume. Upload it again.");

    private final String message;

    FailureReason(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }
}
