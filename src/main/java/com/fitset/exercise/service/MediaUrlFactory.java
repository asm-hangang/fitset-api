package com.fitset.exercise.service;

import com.fitset.common.Implement;
import com.fitset.exercise.domain.MediaAsset;
import org.springframework.beans.factory.annotation.Value;

@Implement
public class MediaUrlFactory {

    private final String baseUrl;

    public MediaUrlFactory(@Value("${fitset.media.base-url}") String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String url(MediaAsset asset, String slug) {
        return baseUrl + asset.path(slug);
    }
}
