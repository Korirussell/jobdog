package dev.jobdog.backend.auth.social;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Comparator;
import java.util.List;

@Component
public class GitHubEmails {

    private static final String EMAILS_ENDPOINT = "https://api.github.com/user/emails";

    private final RestClient client = RestClient.create();

    public List<String> findVerified(String accessToken) {
        List<GitHubEmail> emails = client.get()
                .uri(EMAILS_ENDPOINT)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
        return verifiedPrimaryFirst(emails == null ? List.of() : emails);
    }

    static List<String> verifiedPrimaryFirst(List<GitHubEmail> emails) {
        return emails.stream()
                .filter(GitHubEmail::verified)
                .sorted(Comparator.comparing(GitHubEmail::primary).reversed())
                .map(GitHubEmail::email)
                .toList();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GitHubEmail(String email, boolean primary, boolean verified) {
    }
}
