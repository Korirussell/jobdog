package dev.jobdog.backend.auth.social;

import dev.jobdog.backend.auth.EmailAddresses;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.List;
import java.util.Optional;

public final class SocialProfileReader {

    static final String GITHUB = "github";
    static final String GOOGLE = "google";
    static final String VERIFIED_EMAILS = "jobdog_verified_emails";

    private SocialProfileReader() {
    }

    public static SocialProfile read(String provider, OAuth2User user) {
        SocialProfile profile = switch (provider) {
            case GOOGLE -> readGoogle(user);
            case GITHUB -> readGitHub(user);
            default -> throw new IllegalArgumentException("Unsupported sign-in provider");
        };
        if (profile.verifiedEmails().isEmpty()) {
            throw new UnverifiedSocialEmailException(provider);
        }
        return profile;
    }

    private static SocialProfile readGoogle(OAuth2User user) {
        String email = text(user, "email");
        boolean verified = "true".equalsIgnoreCase(text(user, "email_verified"));
        List<String> emails = verified && !email.isBlank() ? List.of(EmailAddresses.normalize(email)) : List.of();
        return new SocialProfile(GOOGLE, requireSubject(user, "sub"), emails, Optional.empty(), text(user, "name"));
    }

    private static SocialProfile readGitHub(OAuth2User user) {
        List<String> emails = user.getAttribute(VERIFIED_EMAILS) instanceof List<?> found
                ? found.stream().map(Object::toString).map(EmailAddresses::normalize).toList()
                : List.of();
        String login = text(user, "login");
        String name = text(user, "name").isBlank() ? login : text(user, "name");
        Optional<String> placeholder = login.isBlank()
                ? Optional.empty()
                : Optional.of(EmailAddresses.normalize(login + "@users.noreply.github.com"));
        return new SocialProfile(GITHUB, requireSubject(user, "id"), emails, placeholder, name);
    }

    private static String requireSubject(OAuth2User user, String attribute) {
        String subject = text(user, attribute);
        if (subject.isBlank()) {
            throw new IllegalArgumentException("The sign-in provider did not identify the account");
        }
        return subject;
    }

    private static String text(OAuth2User user, String attribute) {
        Object value = user.getAttributes().get(attribute);
        return value == null ? "" : value.toString();
    }
}
