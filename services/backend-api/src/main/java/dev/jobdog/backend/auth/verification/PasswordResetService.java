package dev.jobdog.backend.auth.verification;

import dev.jobdog.backend.auth.session.SessionService;
import dev.jobdog.backend.user.UserEntity;
import dev.jobdog.backend.user.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PasswordResetService {

    private final AccountTokenService tokens;
    private final AccountClaimService claims;
    private final SessionService sessions;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public PasswordResetService(AccountTokenService tokens,
                                AccountClaimService claims,
                                SessionService sessions,
                                UserRepository users,
                                PasswordEncoder passwordEncoder) {
        this.tokens = tokens;
        this.claims = claims;
        this.sessions = sessions;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void reset(String token, String newPassword) {
        UserEntity user = tokens.findOwner(token, TokenPurpose.RESET_PASSWORD);
        tokens.spend(token);
        claims.claim(user);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        sessions.revokeAll(user);
        users.save(user);
    }
}
