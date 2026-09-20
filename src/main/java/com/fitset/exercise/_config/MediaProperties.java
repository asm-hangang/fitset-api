package com.fitset.exercise._config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.media")
public record MediaProperties(String baseUrl) {

    public String url(String key) {
        return baseUrl + "/" + key;
    }
}
