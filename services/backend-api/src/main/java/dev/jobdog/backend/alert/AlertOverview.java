package dev.jobdog.backend.alert;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AlertOverview(boolean emailsOn, boolean closedJobNews, List<Alert> alerts) {

    public record Alert(UUID alertId, String name, Instant createdAt) {
    }
}
