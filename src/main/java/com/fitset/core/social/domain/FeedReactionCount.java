package com.fitset.domain.social.feed.reaction;

import java.util.UUID;

public record FeedReactionCount(
        UUID feedId,
        long likeCount,
        long commentCount
) {
}
