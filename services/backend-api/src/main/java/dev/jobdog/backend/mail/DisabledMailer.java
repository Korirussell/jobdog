package dev.jobdog.backend.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class DisabledMailer implements Mailer {

    private static final Logger LOGGER = LoggerFactory.getLogger(DisabledMailer.class);

    @Override
    public boolean isEnabled() {
        return false;
    }

    @Override
    public void send(String to, String subject, String text) {
        LOGGER.warn("Email is off, so \"{}\" was not sent", subject);
    }
}
