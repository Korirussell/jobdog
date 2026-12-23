package dev.jobdog.backend.resume;

import dev.jobdog.backend.resume.text.ReadabilityCheck;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class ResumeTextService {

    private final ResumeRepository resumes;
    private final StorageService storage;
    private final PdfTextExtractor extractor;

    public ResumeTextService(ResumeRepository resumes, StorageService storage, PdfTextExtractor extractor) {
        this.resumes = resumes;
        this.storage = storage;
        this.extractor = extractor;
    }

    public ExtractedText extracted(UUID userId, UUID resumeId) {
        ResumeEntity resume = resumes.findOwned(resumeId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Resume not found"));
        String text = read(resume);
        return new ExtractedText(text, text.length(), ReadabilityCheck.run(text));
    }

    String read(ResumeEntity resume) {
        if (!ResumeStorageKeys.isStored(resume.getStorageKey())) {
            throw new IllegalArgumentException("We no longer have this file. Upload the resume again.");
        }
        String text = extractor.extractText(storage.getObject(resume.getStorageKey()));
        if (!PdfTextExtractor.isReadable(text)) {
            throw new IllegalArgumentException(FailureReason.NO_TEXT.message());
        }
        return text;
    }

    public record ExtractedText(String text, int characters, List<ReadabilityCheck> checks) {
    }
}
