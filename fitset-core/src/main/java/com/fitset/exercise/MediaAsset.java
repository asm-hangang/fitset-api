package com.fitset.exercise;

public enum MediaAsset {

    EXERCISE_THUMBNAIL("thumbnails", "webp"),
    EXERCISE_VIDEO("videos", "mp4"),
    MUSCLE_THUMBNAIL("muscles", "webp"),
    EQUIPMENT_THUMBNAIL("equipments", "webp");

    private final String directory;
    private final String extension;

    MediaAsset(String directory, String extension) {
        this.directory = directory;
        this.extension = extension;
    }

    String path(String slug) {
        return "/%s/%s.%s".formatted(directory, slug, extension);
    }
}
