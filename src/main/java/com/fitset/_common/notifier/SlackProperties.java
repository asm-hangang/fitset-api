package com.fitset._common.notifier;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.slack")
public record SlackProperties(
        String errorWebhookUrl,
        String reportWebhookUrl
) {
}
