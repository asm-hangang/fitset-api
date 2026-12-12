package com.fitset.core.social.domain;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public enum FeedVisibility {
    PUBLIC,
    PRIVATE;

    public static List<FeedVisibility> visibleTo(UUID authorId, UUID viewerId) {
        return visibleTo(authorId.equals(viewerId));
    }

    public static List<FeedVisibility> visibleToFollowers() {
        return visibleTo(false);
    }

    private static List<FeedVisibility> visibleTo(boolean owner) {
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
