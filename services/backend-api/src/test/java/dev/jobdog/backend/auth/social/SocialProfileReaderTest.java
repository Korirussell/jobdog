package dev.jobdog.backend.auth.social;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SocialProfileReaderTest {

    @Test
    void gitHubProfileEmailIsNotTrustedWithoutTheVerifiedList() {
        var user = user("id", Map.of("id", 7, "login", "dev", "email", "victim@example.com"));
        assertThrows(UnverifiedSocialEmailException.class, () -> SocialProfileReader.read("github", user));
    }

    @Test
    void gitHubUsesOnlyVerifiedAddressesPrimaryFirst() {
        var emails = GitHubEmails.verifiedPrimaryFirst(List.of(
                new GitHubEmails.GitHubEmail("old@example.com", false, true),
                new GitHubEmails.GitHubEmail("unverified@example.com", false, false),
                new GitHubEmails.GitHubEmail("main@example.com", true, true)));
        assertEquals(List.of("main@example.com", "old@example.com"), emails);
    }

    @Test
    void googleEmailMustBeMarkedVerified() {
        var unverified = user("sub", Map.of("sub", "1", "email", "a@example.com", "email_verified", false));
        var missing = user("sub", Map.of("sub", "1", "email", "a@example.com"));
        assertThrows(UnverifiedSocialEmailException.class, () -> SocialProfileReader.read("google", unverified));
        assertThrows(UnverifiedSocialEmailException.class, () -> SocialProfileReader.read("google", missing));
    }

    @Test
    void emailsAreNormalized() {
        var user = user("sub", Map.of("sub", "1", "email", " Person@Example.COM ", "email_verified", "true"));
        assertEquals("person@example.com", SocialProfileReader.read("google", user).primaryEmail());
    }

    private static DefaultOAuth2User user(String nameAttribute, Map<String, Object> attributes) {
        return new DefaultOAuth2User(AuthorityUtils.createAuthorityList("ROLE_USER"), attributes, nameAttribute);
    }
}
