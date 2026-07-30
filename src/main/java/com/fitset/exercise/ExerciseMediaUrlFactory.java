package com.fitset.exercise;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ExerciseMediaUrlFactory {

    private final String baseUrl;

    public ExerciseMediaUrlFactory(@Value("${fitset.media.base-url}") String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String thumbnailUrl(String slug) {
        return baseUrl + "/thumbnails/" + slug + ".webp";
    }

    public String videoUrl(String slug) {
        return baseUrl + "/videos/" + slug + ".mp4";
    }
}
