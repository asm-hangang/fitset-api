package com.fitset.core.infra.slack;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.slack")
public record SlackProperties(
        String errorWebhookUrl,
        String reportWebhookUrl
) {
}
