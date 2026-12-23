package dev.jobdog.backend.auth.verification;

import dev.jobdog.backend.auth.EmailAddresses;
import dev.jobdog.backend.config.AppOAuthProperties;
import dev.jobdog.backend.mail.Mailer;
import dev.jobdog.backend.user.UserEntity;
import dev.jobdog.backend.user.UserRepository;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AccountEmails {

    private final Mailer mailer;
    private final UserRepository users;
    private final AccountTokenService tokens;
    private final AppOAuthProperties site;

    public AccountEmails(Mailer mailer, UserRepository users, AccountTokenService tokens, AppOAuthProperties site) {
        this.mailer = mailer;
        this.users = users;
        this.tokens = tokens;
        this.site = site;
    }

    public boolean areEnabled() {
        return mailer.isEnabled();
    }

    @Async
    @Transactional
    public void sendVerification(UUID userId) {
        if (!mailer.isEnabled()) {
            return;
        }
        users.findById(userId).filter(user -> !user.isEmailVerified()).ifPresent(user -> {
            String token = tokens.issue(user, TokenPurpose.VERIFY_EMAIL);
            mailer.send(user.getEmail(), "Confirm your JobDog email", """
                    Someone used this address to create a JobDog account.

                    If that was you, confirm your email here:
                    %s/verify-email#token=%s

                    The link works once and expires in 24 hours. If it was not you, ignore this email.
                    """.formatted(site.frontendBaseUrl(), token));
        });
    }

    @Async
    public void sendAlreadyRegistered(String email) {
        mailer.send(email, "You already have a JobDog account", """
                Someone tried to create a JobDog account with this address, but you already have one.

                Sign in: %1$s/login
                Forgot your password: %1$s/forgot-password

                If it was not you, ignore this email. Nothing has changed.
                """.formatted(site.frontendBaseUrl()));
    }

    @Async
    @Transactional
    public void sendPasswordReset(String email) {
        if (!mailer.isEnabled()) {
            return;
        }
        users.findFirstByEmailIgnoreCaseOrderByEmailVerifiedAtAscCreatedAtAsc(EmailAddresses.normalize(email))
                .ifPresent(this::sendPasswordResetTo);
    }

    private void sendPasswordResetTo(UserEntity user) {
        String token = tokens.issue(user, TokenPurpose.RESET_PASSWORD);
        mailer.send(user.getEmail(), "Reset your JobDog password", """
                Choose a new JobDog password here:
                %s/reset-password#token=%s

                The link works once and expires in 30 minutes. If you did not ask for it, ignore this email.
                """.formatted(site.frontendBaseUrl(), token));
    }
}
