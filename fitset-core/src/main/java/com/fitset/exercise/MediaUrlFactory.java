package com.fitset.exercise;

public class MediaUrlFactory {

    private final String baseUrl;

    public MediaUrlFactory(String baseUrl) {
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
