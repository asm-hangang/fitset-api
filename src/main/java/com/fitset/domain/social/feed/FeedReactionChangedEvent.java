package com.fitset.domain.social.feed;

import java.util.UUID;

public record FeedReactionChangedEvent(
        UUID feedId,
        FeedReaction reaction,
        long delta
) {
}
