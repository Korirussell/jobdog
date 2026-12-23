package dev.jobdog.backend.mail;

import java.util.Map;

public interface Mailer {

    boolean isEnabled();

    void send(MailMessage message);

    default void send(String to, String subject, String text) {
        send(new MailMessage(to, subject, text, null, Map.of()));
    }
}
