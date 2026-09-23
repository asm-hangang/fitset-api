package com.fitset.social.domain;

import java.util.UUID;

public record FollowerCount(
        UUID userId,
        long count
) {
}
