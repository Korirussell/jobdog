package dev.jobdog.backend.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class LoggingMailer implements Mailer {

    private static final Logger LOGGER = LoggerFactory.getLogger(LoggingMailer.class);

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public void send(MailMessage message) {
        LOGGER.info("Email to {}\nSubject: {}\n\n{}", message.to(), message.subject(), message.text());
    }
}
