package com.fitset.core.social.event;

import com.fitset.core.social.domain.Feed;
import java.util.UUID;

public record FeedLikedEvent(
        Feed feed,
        UUID userId
) {
}
