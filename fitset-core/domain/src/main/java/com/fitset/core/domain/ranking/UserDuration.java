package com.fitset.core.domain.ranking;

import java.util.UUID;

public record UserDuration(
        UUID userId,
        int duration
) {
}
