package com.fitset.admin.metrics.domain;

import com.fitset.core.social.domain.FeedVisibility;

public record VisibilityCount(
        FeedVisibility visibility,
        long feedCount
) {
}
