package com.fitset.core.domain.social;

import java.util.UUID;

public record FeedCount(
        UUID feedId,
        long count
) {
}
