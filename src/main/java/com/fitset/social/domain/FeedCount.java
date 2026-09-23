package com.fitset.social.domain;

import java.util.UUID;

public record FeedCount(
        UUID feedId,
        long count
) {
}
