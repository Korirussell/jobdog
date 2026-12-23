package dev.jobdog.backend.application;

import dev.jobdog.backend.auth.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/applications")
public class UserApplicationController {

    private final ApplicationService applicationService;
    private final CurrentUser currentUser;

    public UserApplicationController(ApplicationService applicationService, CurrentUser currentUser) {
        this.applicationService = applicationService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<ApplicationView> list() {
        return applicationService.list(currentUser.require().userId());
    }

    @PostMapping
    public ApplicationView add(@Valid @RequestBody ManualApplicationRequest request) {
        return applicationService.addManually(currentUser.require().userId(), request);
    }

    @PatchMapping("/{applicationId}/status")
    public ApplicationView updateStatus(@PathVariable UUID applicationId, @RequestBody Map<String, String> body) {
        return applicationService.update(applicationId, currentUser.require().userId(),
                new UpdateApplicationRequest(ApplicationStatus.choice(body.get("status")).name(), null, null, false, false, null, false));
    }

    @PatchMapping("/{applicationId}")
    public ApplicationView update(@PathVariable UUID applicationId, @Valid @RequestBody UpdateApplicationRequest request) {
        return applicationService.update(applicationId, currentUser.require().userId(), request);
    }

    @DeleteMapping("/{applicationId}")
    public ResponseEntity<Void> delete(@PathVariable UUID applicationId) {
        applicationService.delete(applicationId, currentUser.require().userId());
        return ResponseEntity.noContent().build();
    }
}
