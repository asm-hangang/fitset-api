package com.fitset.ranking.domain;

import java.util.UUID;

public record UserDuration(
        UUID userId,
        int duration
) {
}
