package dev.jobdog.backend.alert;

import dev.jobdog.backend.auth.CurrentUser;
import dev.jobdog.backend.ratelimit.ClientAddress;
import dev.jobdog.backend.ratelimit.RateLimiter;
import dev.jobdog.backend.ratelimit.RateLimits;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class AlertController {

    private final AlertService alerts;
    private final CurrentUser currentUser;
    private final RateLimiter rateLimiter;
    private final RateLimits limits;

    public AlertController(AlertService alerts, CurrentUser currentUser, RateLimiter rateLimiter, RateLimits limits) {
        this.alerts = alerts;
        this.currentUser = currentUser;
        this.rateLimiter = rateLimiter;
        this.limits = limits;
    }

    @GetMapping("/api/v1/alerts")
    public AlertOverview overview() {
        return alerts.overview(currentUser.require().userId());
    }

    @PostMapping("/api/v1/alerts")
    public AlertOverview create(@Valid @RequestBody NewAlert request) {
        return alerts.create(currentUser.require().userId(), request.name(), request.criteria());
    }

    @PutMapping("/api/v1/alerts/preferences")
    public AlertOverview setPreferences(@RequestBody Preferences request) {
        return alerts.setPreferences(currentUser.require().userId(), request.emailsOn(), request.closedJobNews());
    }

    @DeleteMapping("/api/v1/alerts/{alertId}")
    public AlertOverview delete(@PathVariable UUID alertId) {
        return alerts.delete(currentUser.require().userId(), alertId);
    }

    @PostMapping("/api/v1/public/alerts/unsubscribe")
    public ResponseEntity<Void> unsubscribe(@RequestParam UUID key, HttpServletRequest request) {
        rateLimiter.require(limits.authPerAddress(), ClientAddress.of(request));
        alerts.unsubscribe(key);
        return ResponseEntity.noContent().build();
    }

    public record NewAlert(@NotBlank @Size(max = 200) String name, @NotNull @Valid AlertCriteria criteria) {
    }

    public record Preferences(boolean emailsOn, boolean closedJobNews) {
    }
}
