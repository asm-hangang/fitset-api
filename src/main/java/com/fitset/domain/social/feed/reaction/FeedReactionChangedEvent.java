package com.fitset.domain.social.feed.reaction;

import java.util.UUID;

public record FeedReactionChangedEvent(
        UUID feedId,
        FeedReaction reaction,
        long delta
) {
}
