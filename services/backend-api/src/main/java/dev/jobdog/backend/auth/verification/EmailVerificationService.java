package dev.jobdog.backend.auth.verification;

import dev.jobdog.backend.user.UserEntity;
import dev.jobdog.backend.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;

@Service
public class EmailVerificationService {

    private final AccountTokenService tokens;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public EmailVerificationService(AccountTokenService tokens, UserRepository users, PasswordEncoder passwordEncoder) {
        this.tokens = tokens;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void verify(String token, String password, UUID signedInUserId) {
        UserEntity user = tokens.findOwner(token, TokenPurpose.VERIFY_EMAIL);
        if (!user.getId().equals(signedInUserId) && !passwordMatches(password, user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Enter your JobDog password to confirm this email.");
        }
        tokens.spend(token);
        user.setEmailVerifiedAt(Instant.now());
        users.save(user);
    }

    private boolean passwordMatches(String password, UserEntity user) {
        return password != null && user.hasPassword() && passwordEncoder.matches(password, user.getPasswordHash());
    }
}
