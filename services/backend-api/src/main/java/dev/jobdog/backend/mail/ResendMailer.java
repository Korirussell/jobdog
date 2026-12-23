package dev.jobdog.backend.mail;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

class ResendMailer implements Mailer {

    private final RestClient client;
    private final String from;

    ResendMailer(MailProperties properties) {
        this.from = properties.from();
        this.client = RestClient.builder()
                .baseUrl("https://api.resend.com")
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.apiKey())
                .build();
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public void send(String to, String subject, String text) {
        client.post()
                .uri("/emails")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("from", from, "to", List.of(to), "subject", subject, "text", text))
                .retrieve()
                .toBodilessEntity();
    }
}
