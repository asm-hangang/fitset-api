package com.fitset.exercise.domain;

import java.util.UUID;

public record Equipment(
        UUID id,
        String name,
        String description,
        String thumbnailUrl
) {
}
