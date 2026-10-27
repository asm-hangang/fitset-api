package com.fitset.core.domain.social;

import java.util.UUID;

public record FollowerCount(
        UUID userId,
        long count
) {
}
