package com.fitset.core.domain.social.feed;

import java.util.UUID;

public record FeedLikedEvent(
        Feed feed,
        UUID userId
) {
}
