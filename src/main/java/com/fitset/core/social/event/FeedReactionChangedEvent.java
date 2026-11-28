package com.fitset.core.social.event;

import com.fitset.core.social.domain.FeedReaction;
import java.util.UUID;

public record FeedReactionChangedEvent(
        UUID feedId,
        FeedReaction reaction,
        long delta
) {
}
