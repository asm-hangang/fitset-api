package com.fitset.exercise.domain;

import java.util.UUID;

public record Muscle(
        UUID id,
        String name,
        String description,
        String thumbnailUrl,
        int recoveryHalfLifeHours
) {
}
