package com.fitset.domain.social.feed;

import java.util.UUID;

public record FeedCount(
        UUID feedId,
        long count
) {
}
