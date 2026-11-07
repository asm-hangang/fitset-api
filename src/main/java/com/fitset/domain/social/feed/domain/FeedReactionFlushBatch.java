package com.fitset.domain.social.feed.domain;

import java.util.List;
import java.util.UUID;

public record FeedReactionFlushBatch(
        UUID batchId,
        List<FeedReactionCount> deltas
) {
}
