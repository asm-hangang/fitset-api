package com.fitset.api.notification.client;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.firebase")
public record FirebaseProperties(
        String serviceAccount
) {
}
