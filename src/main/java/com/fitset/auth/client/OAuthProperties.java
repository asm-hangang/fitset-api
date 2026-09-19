package com.fitset.auth.client;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.oauth")
public record OAuthProperties(
        Kakao kakao,
        Google google
) {

    public record Kakao(
            String userInfoUri
    ) {
    }

    public record Google(
            String certsUri,
            String clientId
    ) {
    }
}
