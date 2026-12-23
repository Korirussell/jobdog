package dev.jobdog.backend.alert;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "app.alerts")
public record AlertProperties(String apiBaseUrl, @DefaultValue("13") int sendAfterHourUtc) {
}
