package dev.jobdog.backend.auth.social;

import dev.jobdog.backend.auth.verification.AccountClaimService;
import dev.jobdog.backend.user.UserEntity;
import dev.jobdog.backend.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
public class SocialLoginService {

    private final SocialIdentityRepository identities;
    private final UserRepository users;
    private final AccountClaimService claims;

    public SocialLoginService(SocialIdentityRepository identities, UserRepository users, AccountClaimService claims) {
        this.identities = identities;
        this.users = users;
        this.claims = claims;
    }

    @Transactional
    public UserEntity signIn(SocialProfile profile) {
        return identities.findUser(profile.provider(), profile.subject())
                .orElseGet(() -> link(profile));
    }

    private UserEntity link(SocialProfile profile) {
        UserEntity user = findByVerifiedEmail(profile)
                .or(() -> findPlaceholderAccount(profile))
                .orElseGet(() -> create(profile));
        claims.claim(user);
        identities.save(new SocialIdentityEntity(user, profile.provider(), profile.subject()));
        return user;
    }

    private Optional<UserEntity> findByVerifiedEmail(SocialProfile profile) {
        return profile.verifiedEmails().stream()
                .map(users::findFirstByEmailIgnoreCaseOrderByEmailVerifiedAtAscCreatedAtAsc)
                .flatMap(Optional::stream)
                .findFirst();
    }

    private Optional<UserEntity> findPlaceholderAccount(SocialProfile profile) {
        return profile.placeholderEmail()
                .flatMap(users::findFirstByEmailIgnoreCaseOrderByEmailVerifiedAtAscCreatedAtAsc)
                .filter(user -> !user.hasPassword())
                .map(user -> {
                    user.setEmail(profile.primaryEmail());
                    return users.save(user);
                });
    }

    private UserEntity create(SocialProfile profile) {
        String email = profile.primaryEmail();
        String name = profile.name().isBlank() ? email.substring(0, email.indexOf('@')) : profile.name();
        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setDisplayName(name.substring(0, Math.min(name.length(), 120)));
        user.setPasswordHash(UserEntity.SOCIAL_LOGIN_ONLY);
        user.setEmailVerifiedAt(Instant.now());
        return users.save(user);
    }
}
