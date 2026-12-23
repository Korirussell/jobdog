package dev.jobdog.backend.application;

import dev.jobdog.backend.auth.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/jobs/{jobId}/applications")
public class ApplicationController {

    private final ApplicationService applicationService;
    private final CurrentUser currentUser;

    public ApplicationController(ApplicationService applicationService,
                                  CurrentUser currentUser) {
        this.applicationService = applicationService;
        this.currentUser = currentUser;
    }

    @PostMapping("/opened")
    public ResponseEntity<ApplicationView> opened(@PathVariable UUID jobId) {
        return ResponseEntity.ok(applicationService.open(currentUser.require().userId(), jobId));
    }

    @PostMapping
    public ResponseEntity<ApplicationView> createApplication(@PathVariable UUID jobId,
                                                                 @RequestBody(required = false) CreateApplicationRequest request) {
        return ResponseEntity.ok(applicationService.apply(
                currentUser.require().userId(), jobId, request == null ? null : request.resumeId()));
    }
}
