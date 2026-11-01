package com.fitset.domain.social.feed;

import java.util.List;
import java.util.UUID;

public record FeedReactionFlushBatch(
        UUID batchId,
        List<FeedReactionCount> deltas
) {
}
