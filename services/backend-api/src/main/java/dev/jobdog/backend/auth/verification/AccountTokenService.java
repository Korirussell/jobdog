package dev.jobdog.backend.auth.verification;

import dev.jobdog.backend.auth.SecretTokens;
import dev.jobdog.backend.user.UserEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class AccountTokenService {

    private final AccountTokenRepository tokens;

    public AccountTokenService(AccountTokenRepository tokens) {
        this.tokens = tokens;
    }

    @Transactional
    public String issue(UserEntity user, TokenPurpose purpose) {
        tokens.deleteForUser(user.getId(), purpose);
        String token = SecretTokens.generate();
        tokens.save(new AccountTokenEntity(
                user, purpose, SecretTokens.hash(token), Instant.now().plus(purpose.lifetime())));
        return token;
    }

    @Transactional(readOnly = true)
    public UserEntity findOwner(String token, TokenPurpose purpose) {
        return tokens.findOwner(SecretTokens.hash(token), purpose, Instant.now())
                .orElseThrow(InvalidAccountTokenException::new);
    }

    @Transactional
    public void spend(String token) {
        if (tokens.spend(SecretTokens.hash(token), Instant.now()) != 1) {
            throw new InvalidAccountTokenException();
        }
    }

    @Transactional
    public void discardAll(UserEntity user) {
        tokens.deleteAllForUser(user.getId());
    }
}
