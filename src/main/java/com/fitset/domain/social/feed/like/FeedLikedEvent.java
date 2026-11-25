package com.fitset.domain.social.feed.like;

import com.fitset.domain.social.feed.Feed;
import java.util.UUID;

public record FeedLikedEvent(
        Feed feed,
        UUID userId
) {
}
