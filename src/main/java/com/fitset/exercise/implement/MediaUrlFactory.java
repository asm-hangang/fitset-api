package com.fitset.exercise.implement;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class MediaUrlFactory {

    private final String baseUrl;

    public MediaUrlFactory(@Value("${fitset.media.base-url}") String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String url(String key) {
        return baseUrl + "/" + key;
    }
}
