package com.fitset.domain.social.feed;

import java.time.Instant;
import java.util.UUID;

public record TimelineEntry(
        UUID feedId,
        Instant createdAt
) {
}
