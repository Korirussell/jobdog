package dev.jobdog.backend.usage;

import dev.jobdog.backend.ratelimit.ClientAddress;
import dev.jobdog.backend.ratelimit.RateLimiter;
import dev.jobdog.backend.ratelimit.RateLimits;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UsageController {

    enum Event {
        VISIT,
        APPLY_CLICK,
        SHARE
    }

    private final JdbcTemplate jdbc;
    private final RateLimiter rateLimiter;
    private final RateLimits limits;

    public UsageController(JdbcTemplate jdbc, RateLimiter rateLimiter, RateLimits limits) {
        this.jdbc = jdbc;
        this.rateLimiter = rateLimiter;
        this.limits = limits;
    }

    @PostMapping("/api/v1/public/usage/{event}")
    public ResponseEntity<Void> count(@PathVariable Event event, HttpServletRequest request) {
        rateLimiter.require(limits.usageCounts(), ClientAddress.of(request));
        jdbc.update("INSERT INTO usage_counts (day, event, count) VALUES (current_date, ?, 1) "
                + "ON CONFLICT (day, event) DO UPDATE SET count = usage_counts.count + 1", event.name());
        return ResponseEntity.noContent().build();
    }
}
