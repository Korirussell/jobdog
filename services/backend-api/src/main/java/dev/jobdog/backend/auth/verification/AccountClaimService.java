package dev.jobdog.backend.auth.verification;

import dev.jobdog.backend.auth.session.SessionService;
import dev.jobdog.backend.user.UserEntity;
import dev.jobdog.backend.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class AccountClaimService {

    private final UserRepository users;
    private final SessionService sessions;
    private final AccountTokenService tokens;

    public AccountClaimService(UserRepository users, SessionService sessions, AccountTokenService tokens) {
        this.users = users;
        this.sessions = sessions;
        this.tokens = tokens;
    }

    @Transactional
    public void claim(UserEntity user) {
        if (user.isEmailVerified()) {
            return;
        }
        tokens.discardAll(user);
        user.setPasswordHash(UserEntity.SOCIAL_LOGIN_ONLY);
        user.setProfileVisibility("PRIVATE");
        user.setShareResume(false);
        user.setShareName(null);
        user.setEmailVerifiedAt(Instant.now());
        sessions.revokeAll(user);
        users.save(user);
    }
}
