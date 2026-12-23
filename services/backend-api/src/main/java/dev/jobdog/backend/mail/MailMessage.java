package dev.jobdog.backend.mail;

import java.util.Map;

public record MailMessage(String to, String subject, String text, String idempotencyKey, Map<String, String> headers) {
}
