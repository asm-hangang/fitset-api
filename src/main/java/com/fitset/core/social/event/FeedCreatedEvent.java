package com.fitset.domain.social.feed;

import java.util.UUID;

public record FeedCreatedEvent(
        UUID feedId
) {
}
