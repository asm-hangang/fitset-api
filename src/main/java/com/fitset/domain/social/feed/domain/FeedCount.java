package com.fitset.domain.social.feed.domain;

import java.util.UUID;

public record FeedCount(
        UUID feedId,
        long count
) {
}
