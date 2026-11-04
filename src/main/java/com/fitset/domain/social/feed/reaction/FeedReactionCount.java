package com.fitset.domain.social.feed.reaction;

import java.util.UUID;

public record FeedReactionCount(
        UUID feedId,
        long likeCount,
        long commentCount
) {

    public FeedReactionCount plus(FeedReactionCount delta) {
        return new FeedReactionCount(feedId, likeCount + delta.likeCount(), commentCount + delta.commentCount());
    }
}
