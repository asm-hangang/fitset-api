package com.fitset.exercise;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class MediaUrlFactory {

    private final String baseUrl;

    public MediaUrlFactory(@Value("${fitset.media.base-url}") String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String exerciseThumbnailUrl(String slug) {
        return baseUrl + "/thumbnails/" + slug + ".webp";
    }

    public String exerciseVideoUrl(String slug) {
        return baseUrl + "/videos/" + slug + ".mp4";
    }

    public String muscleThumbnailUrl(String slug) {
        return baseUrl + "/muscles/" + slug + ".webp";
    }

    public String equipmentThumbnailUrl(String slug) {
        return baseUrl + "/equipments/" + slug + ".webp";
    }
}
