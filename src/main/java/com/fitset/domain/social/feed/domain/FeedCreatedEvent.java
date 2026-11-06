package com.fitset.domain.social.feed.domain;

import java.util.UUID;

public record FeedCreatedEvent(
        UUID feedId
) {
}
