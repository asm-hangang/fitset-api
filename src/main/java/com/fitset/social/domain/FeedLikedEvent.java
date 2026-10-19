package com.fitset.social.domain;

import java.util.UUID;

public record FeedLikedEvent(
        Feed feed,
        UUID userId
) {
}
