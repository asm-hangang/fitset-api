package com.fitset.domain.social.feed.reaction;

import java.util.List;
import java.util.UUID;

public record FeedReactionFlushBatch(
        UUID batchId,
        List<FeedReactionCount> deltas
) {
}
