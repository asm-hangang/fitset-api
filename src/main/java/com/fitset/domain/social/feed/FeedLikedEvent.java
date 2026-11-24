package com.fitset.domain.social.feed;

import java.util.UUID;

public record FeedLikedEvent(
        Feed feed,
        UUID userId
) {
}
