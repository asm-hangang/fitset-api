package com.fitset.domain.social.feed.domain;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record FeedSummary(
        UUID feedId,
        UUID userId,
        UUID workoutId,
        String title,
        @Nullable String content
) {
}
