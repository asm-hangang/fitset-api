package com.fitset.auth.domain;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.test-login")
public record TestLoginProperties(
        String providerUserId
) {

    public boolean enabled() {
        return providerUserId != null && !providerUserId.isBlank();
    }
}
