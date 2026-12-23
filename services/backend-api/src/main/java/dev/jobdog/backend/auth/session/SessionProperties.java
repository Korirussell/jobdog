package dev.jobdog.backend.auth.session;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.session")
public record SessionProperties(
        @DefaultValue("P7D") Duration duration,
        @DefaultValue("true") boolean cookieSecure,
        @DefaultValue("true") boolean legacyTokens
) {
}
