package com.fitset.core.domain.social;

import java.util.UUID;

public record FeedLikedEvent(
        Feed feed,
        UUID userId
) {
}
