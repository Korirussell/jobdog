package dev.jobdog.backend.mail;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MailConfig {

    @Bean
    public Mailer mailer(MailProperties properties) {
        return switch (properties.mode()) {
            case OFF -> new DisabledMailer();
            case LOG -> new LoggingMailer();
            case RESEND -> {
                if (properties.apiKey().isBlank()) {
                    throw new IllegalStateException("APP_MAIL_API_KEY is required when APP_MAIL_MODE is RESEND");
                }
                yield new ResendMailer(properties);
            }
        };
    }
}
