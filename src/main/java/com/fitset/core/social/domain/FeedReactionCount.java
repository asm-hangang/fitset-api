package com.fitset.core.social.domain;

import java.util.UUID;

public record FeedReactionCount(
        UUID feedId,
        long likeCount,
        long commentCount
) {
}
