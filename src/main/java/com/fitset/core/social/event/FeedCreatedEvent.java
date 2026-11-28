package com.fitset.core.social.event;

import java.util.UUID;

public record FeedCreatedEvent(
        UUID feedId
) {
}
