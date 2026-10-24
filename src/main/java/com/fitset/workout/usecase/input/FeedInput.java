package com.fitset.workout.usecase.input;

import com.fitset.social.domain.FeedVisibility;
import jakarta.validation.constraints.NotNull;

public record FeedInput(
        String content,
        @NotNull FeedVisibility visibility,
        Boolean hideWeight,
        Boolean hideHeartRate
) {
}
