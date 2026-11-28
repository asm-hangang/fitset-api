package com.fitset.core.social.event;

import java.util.UUID;

public record UnfollowedEvent(
        UUID followerId,
        UUID followeeId
) {
}
