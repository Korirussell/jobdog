package dev.jobdog.backend.account;

import dev.jobdog.backend.auth.CurrentUser;
import dev.jobdog.backend.auth.session.SessionCookie;
import dev.jobdog.backend.ratelimit.RateLimiter;
import dev.jobdog.backend.ratelimit.RateLimits;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/account")
public class AccountController {

    private final AccountDeletionService deletion;
    private final CurrentUser currentUser;
    private final SessionCookie cookie;
    private final RateLimiter rateLimiter;
    private final RateLimits limits;

    public AccountController(AccountDeletionService deletion,
                             CurrentUser currentUser,
                             SessionCookie cookie,
                             RateLimiter rateLimiter,
                             RateLimits limits) {
        this.deletion = deletion;
        this.currentUser = currentUser;
        this.cookie = cookie;
        this.rateLimiter = rateLimiter;
        this.limits = limits;
    }

    @PostMapping("/delete")
    public ResponseEntity<Void> deleteAccount(@Valid @RequestBody DeleteAccountRequest body, HttpServletResponse response) {
        UUID userId = currentUser.require().userId();
        rateLimiter.require(limits.signInPerAccount(), userId);
        deletion.delete(userId, body.confirmEmail(), body.password());
        cookie.clear(response);
        return ResponseEntity.noContent().build();
    }

    public record DeleteAccountRequest(@NotBlank String confirmEmail, String password) {
    }
}
