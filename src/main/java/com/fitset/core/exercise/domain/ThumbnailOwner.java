package com.fitset.core.exercise.domain;

public interface ThumbnailOwner {
    String getThumbnailKey();

    void changeThumbnail(String thumbnailKey);
}
