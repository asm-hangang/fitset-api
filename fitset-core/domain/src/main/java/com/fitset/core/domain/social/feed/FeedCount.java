package com.fitset.core.domain.social.feed;

import java.util.UUID;

public record FeedCount(
        UUID feedId,
        long count
) {
}
