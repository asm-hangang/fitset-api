package com.fitset.core.training.domain;

import org.jspecify.annotations.Nullable;

public record WorkoutShare(
        @Nullable String content,
        boolean publiclyVisible,
        @Nullable Boolean hideWeight,
        @Nullable Boolean hideHeartRate
) {
}
