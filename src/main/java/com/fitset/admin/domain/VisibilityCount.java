package com.fitset.admin.domain;

import com.fitset.domain.social.feed.FeedVisibility;

public record VisibilityCount(
        FeedVisibility visibility,
        long feedCount
) {
}
