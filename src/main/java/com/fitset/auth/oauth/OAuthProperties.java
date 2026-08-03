package com.fitset.auth.oauth;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.oauth")
public record OAuthProperties(Provider kakao, Provider google) {

    public record Provider(String userInfoUri) {
    }
}
