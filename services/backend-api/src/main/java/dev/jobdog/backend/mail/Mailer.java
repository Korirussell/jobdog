package dev.jobdog.backend.mail;

public interface Mailer {

    boolean isEnabled();

    void send(String to, String subject, String text);
}
