package dev.jobdog.backend.auth;

import dev.jobdog.backend.auth.session.SessionCookie;
import dev.jobdog.backend.auth.session.SessionService;
import dev.jobdog.backend.ratelimit.ClientAddress;
import dev.jobdog.backend.ratelimit.RateLimiter;
import dev.jobdog.backend.ratelimit.RateLimits;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final CurrentUser currentUser;
    private final SessionService sessions;
    private final SessionCookie cookie;
    private final RateLimiter rateLimiter;
    private final RateLimits limits;

    public AuthController(AuthService authService,
                          CurrentUser currentUser,
                          SessionService sessions,
                          SessionCookie cookie,
                          RateLimiter rateLimiter,
                          RateLimits limits) {
        this.authService = authService;
        this.currentUser = currentUser;
        this.sessions = sessions;
        this.cookie = cookie;
        this.rateLimiter = rateLimiter;
        this.limits = limits;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest body,
                                                 HttpServletRequest request,
                                                 HttpServletResponse response) {
        String address = ClientAddress.of(request);
        rateLimiter.require(limits.authPerAddress(), address);
        rateLimiter.require(limits.signInPerAccount(), address + "|" + body.email());
        return ResponseEntity.ok(startSession(authService.register(body), response));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest body,
                                              HttpServletRequest request,
                                              HttpServletResponse response) {
        String address = ClientAddress.of(request);
        rateLimiter.require(limits.authPerAddress(), address);
        rateLimiter.require(limits.signInPerAccount(), address + "|" + body.email());
        return ResponseEntity.ok(startSession(authService.login(body), response));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        Optional<String> token = cookie.read(request);
        token.ifPresent(sessions::revoke);
        if (token.isEmpty()) {
            currentUser.get().ifPresent(user -> sessions.revokeLegacyTokens(user.userId()));
        }
        cookie.clear(response);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/session/upgrade")
    public ResponseEntity<Void> upgradeSession(HttpServletResponse response) {
        cookie.write(response, sessions.issue(currentUser.require().userId()));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me() {
        return ResponseEntity.ok(authService.getUserProfile(currentUser.require().userId()));
    }

    @PatchMapping("/me")
    public ResponseEntity<Map<String, Object>> updateProfile(@Valid @RequestBody UpdateProfileRequest body) {
        return ResponseEntity.ok(authService.updateProfile(currentUser.require().userId(), body));
    }

    private AuthResponse startSession(AuthResponse result, HttpServletResponse response) {
        if (result.status() == AuthResponse.Status.SIGNED_IN) {
            cookie.write(response, sessions.issue(result.userId()));
        }
        return result;
    }
}
