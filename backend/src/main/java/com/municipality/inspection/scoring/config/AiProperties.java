package com.municipality.inspection.scoring.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.ai")
public record AiProperties(
        AiProviderType provider,
        String apiKey,
        String baseUrl,
        String model,
        int timeoutSeconds
) {
}
