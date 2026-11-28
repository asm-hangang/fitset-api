package com.fitset.core.social.domain;

import java.time.Instant;
import java.util.UUID;

public record TimelineEntry(
        UUID feedId,
        Instant createdAt
) {
}
