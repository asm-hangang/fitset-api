package com.fitset.admin.domain;

import java.util.UUID;

public record ExerciseStat(
        UUID exerciseId,
        long workoutCount,
        long userCount,
        long setCount
) {
}
