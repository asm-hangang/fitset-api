package com.fitset.domain.social.follow;

import java.util.UUID;

public record UnfollowedEvent(
        UUID followerId,
        UUID followeeId
) {
}
