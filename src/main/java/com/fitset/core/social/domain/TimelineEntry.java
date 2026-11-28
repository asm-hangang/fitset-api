package com.fitset.domain.social.feed.timeline;

import java.time.Instant;
import java.util.UUID;

public record TimelineEntry(
        UUID feedId,
        Instant createdAt
) {
}
