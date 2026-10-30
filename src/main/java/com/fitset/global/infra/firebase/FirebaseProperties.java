package com.fitset.global.infra.firebase;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.firebase")
public record FirebaseProperties(
        String serviceAccount
) {
}
