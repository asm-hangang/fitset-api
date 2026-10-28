package com.fitset.core.domain.social.follow;

import java.util.UUID;

public record FollowerCount(
        UUID userId,
        long count
) {
}
