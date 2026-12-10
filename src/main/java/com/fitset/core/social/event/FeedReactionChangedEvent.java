package com.fitset.core.social.event;

import com.fitset.core.social.domain.FeedReaction;
import java.util.UUID;

public record FeedReactionChangedEvent(UUID feedId, FeedReaction reaction, long delta) {

    public static FeedReactionChangedEvent liked(UUID feedId) {
        return new FeedReactionChangedEvent(feedId, FeedReaction.LIKE, 1);
    }

    public static FeedReactionChangedEvent unliked(UUID feedId) {
        return new FeedReactionChangedEvent(feedId, FeedReaction.LIKE, -1);
    }

    public static FeedReactionChangedEvent commented(UUID feedId) {
        return new FeedReactionChangedEvent(feedId, FeedReaction.COMMENT, 1);
    }

    public static FeedReactionChangedEvent commentsRemoved(UUID feedId, long count) {
        return new FeedReactionChangedEvent(feedId, FeedReaction.COMMENT, -count);
    }
}
