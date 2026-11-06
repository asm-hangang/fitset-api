package com.fitset.domain.social.feed.domain;

import java.util.UUID;

public record FeedLikedEvent(
        Feed feed,
        UUID userId
) {
}
