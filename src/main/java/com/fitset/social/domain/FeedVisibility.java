package com.fitset.social.domain;

import java.util.Arrays;
import java.util.List;

public enum FeedVisibility {

    PUBLIC,
    FOLLOWERS,
    PRIVATE;

    public static List<FeedVisibility> visibleTo(boolean owner, boolean follower) {
        return Arrays.stream(values())
                .filter(visibility -> visibility.isVisibleTo(owner, follower))
                .toList();
    }

    public boolean isVisibleTo(boolean owner, boolean follower) {
        return switch (this) {
            case PUBLIC -> true;
            case FOLLOWERS -> owner || follower;
            case PRIVATE -> owner;
        };
    }
}
