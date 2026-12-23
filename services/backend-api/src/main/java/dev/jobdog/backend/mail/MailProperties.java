package dev.jobdog.backend.mail;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "app.mail")
public record MailProperties(
        @DefaultValue("OFF") Mode mode,
        @DefaultValue("") String apiKey,
        @DefaultValue("JobDog <no-reply@jobdog.dev>") String from
) {

    public enum Mode {
        OFF,
        LOG,
        RESEND
    }
}
