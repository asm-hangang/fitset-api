package com.fitset.domain.social.feed.domain;

import java.util.Arrays;
import java.util.List;

public enum FeedVisibility {

    PUBLIC,
    PRIVATE;

    public static List<FeedVisibility> visibleTo(boolean owner) {
        return Arrays.stream(values())
                .filter(visibility -> visibility.isVisibleTo(owner))
                .toList();
    }

    public boolean isVisibleTo(boolean owner) {
        return switch (this) {
            case PUBLIC -> true;
            case PRIVATE -> owner;
        };
    }
}
