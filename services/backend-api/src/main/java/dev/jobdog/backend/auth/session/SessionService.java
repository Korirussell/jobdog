package dev.jobdog.backend.auth.session;

import dev.jobdog.backend.auth.SecretTokens;
import dev.jobdog.backend.user.UserEntity;
import dev.jobdog.backend.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class SessionService {

    private final SessionRepository sessions;
    private final UserRepository users;
    private final SessionProperties properties;

    public SessionService(SessionRepository sessions, UserRepository users, SessionProperties properties) {
        this.sessions = sessions;
        this.users = users;
        this.properties = properties;
    }

    @Transactional
    public IssuedSession issue(UUID userId) {
        Instant now = Instant.now();
        sessions.deleteExpiredForUser(userId, now);
        String token = SecretTokens.generate();
        Instant expiresAt = now.plus(properties.duration());
        UserEntity user = users.getReferenceById(userId);
        sessions.save(new SessionEntity(user, SecretTokens.hash(token), expiresAt));
        return new IssuedSession(token, expiresAt);
    }

    @Transactional(readOnly = true)
    public Optional<UserEntity> findUser(String token) {
        return sessions.findActiveUser(SecretTokens.hash(token), Instant.now());
    }

    @Transactional
    public void revoke(String token) {
        sessions.deleteByTokenHash(SecretTokens.hash(token));
    }

    @Transactional
    public void revokeAll(UserEntity user) {
        sessions.deleteAllForUser(user.getId());
        user.setSessionsValidFrom(Instant.now());
        users.save(user);
    }

    @Transactional
    public void revokeLegacyTokens(UUID userId) {
        users.findById(userId).ifPresent(user -> user.setSessionsValidFrom(Instant.now()));
    }
}
