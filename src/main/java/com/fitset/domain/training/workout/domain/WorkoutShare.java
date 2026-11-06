package com.fitset.domain.training.workout.domain;

import org.jspecify.annotations.Nullable;

public record WorkoutShare(
        @Nullable String content,
        boolean publiclyVisible,
        @Nullable Boolean hideWeight,
        @Nullable Boolean hideHeartRate
) {
}
