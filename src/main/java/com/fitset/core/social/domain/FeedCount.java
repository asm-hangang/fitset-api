package com.fitset.core.social.domain;

import java.util.UUID;

public record FeedCount(
        UUID feedId,
        long count
) {
}
