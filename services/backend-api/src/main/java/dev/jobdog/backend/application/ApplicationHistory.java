package dev.jobdog.backend.application;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Component
public class ApplicationHistory {

    private static final Duration UNDO_WINDOW = Duration.ofMinutes(10);

    private final ApplicationEventRepository events;

    public ApplicationHistory(ApplicationEventRepository events) {
        this.events = events;
    }

    void record(ApplicationEntity application, ApplicationStatus status, Instant when) {
        List<ApplicationEventEntity> latest = events.findByApplication_IdOrderByChangedAtDescCreatedAtDesc(application.getId());
        if (!latest.isEmpty() && latest.getFirst().getStatus().shown() == status) {
            return;
        }
        boolean undoesTheLastChange = latest.size() > 1
                && latest.get(1).getStatus().shown() == status
                && latest.getFirst().getCreatedAt().isAfter(when.minus(UNDO_WINDOW));
        if (undoesTheLastChange) {
            events.delete(latest.getFirst());
        } else {
            events.save(new ApplicationEventEntity(application, status, when));
        }
    }
}
