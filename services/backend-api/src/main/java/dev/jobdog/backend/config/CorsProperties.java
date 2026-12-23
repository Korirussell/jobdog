package dev.jobdog.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(List<String> allowedOrigins) {

    public List<String> origins() {
        return allowedOrigins == null
                ? List.of()
                : allowedOrigins.stream().filter(origin -> origin != null && !origin.isBlank()).toList();
    }
}
