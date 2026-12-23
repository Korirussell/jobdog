package dev.jobdog.backend.auth.verification;

import dev.jobdog.backend.auth.AuthenticatedUser;
import dev.jobdog.backend.auth.CurrentUser;
import dev.jobdog.backend.ratelimit.ClientAddress;
import dev.jobdog.backend.ratelimit.RateLimiter;
import dev.jobdog.backend.ratelimit.RateLimits;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AccountRecoveryController {

    private final AccountEmails emails;
    private final EmailVerificationService verification;
    private final PasswordResetService passwordReset;
    private final CurrentUser currentUser;
    private final RateLimiter rateLimiter;
    private final RateLimits limits;

    public AccountRecoveryController(AccountEmails emails,
                                     EmailVerificationService verification,
                                     PasswordResetService passwordReset,
                                     CurrentUser currentUser,
                                     RateLimiter rateLimiter,
                                     RateLimits limits) {
        this.emails = emails;
        this.verification = verification;
        this.passwordReset = passwordReset;
        this.currentUser = currentUser;
        this.rateLimiter = rateLimiter;
        this.limits = limits;
    }

    @PostMapping("/email/verify")
    public ResponseEntity<Void> verifyEmail(@Valid @RequestBody VerifyEmailRequest body, HttpServletRequest request) {
        rateLimiter.require(limits.authPerAddress(), ClientAddress.of(request));
        verification.verify(body.token(), body.password(),
                currentUser.get().map(AuthenticatedUser::userId).orElse(null));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/email/resend")
    public ResponseEntity<Map<String, Boolean>> resendVerification() {
        AuthenticatedUser user = currentUser.require();
        rateLimiter.require(limits.emailsPerRecipient(), user.email());
        emails.sendVerification(user.userId());
        return ResponseEntity.accepted().body(Map.of("emailEnabled", emails.areEnabled()));
    }

    @PostMapping("/password/forgot")
    public ResponseEntity<Map<String, Boolean>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest body,
                                                               HttpServletRequest request) {
        rateLimiter.require(limits.authPerAddress(), ClientAddress.of(request));
        rateLimiter.require(limits.emailsPerRecipient(), body.email());
        emails.sendPasswordReset(body.email());
        return ResponseEntity.accepted().body(Map.of("emailEnabled", emails.areEnabled()));
    }

    @PostMapping("/password/reset")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest body, HttpServletRequest request) {
        rateLimiter.require(limits.authPerAddress(), ClientAddress.of(request));
        passwordReset.reset(body.token(), body.password());
        return ResponseEntity.noContent().build();
    }

    public record VerifyEmailRequest(@NotBlank String token, String password) {
    }

    public record ForgotPasswordRequest(@Email @NotBlank String email) {
    }

    public record ResetPasswordRequest(@NotBlank String token, @NotBlank @Size(min = 8, max = 255) String password) {
    }
}
