package dev.jobdog.backend.auth.social;

import java.util.List;
import java.util.Optional;

public record SocialProfile(
        String provider,
        String subject,
        List<String> verifiedEmails,
        Optional<String> placeholderEmail,
        String name
) {

    public String primaryEmail() {
        return verifiedEmails.getFirst();
    }
}
