package com.fitset.api.workout.usecase.input;

import com.fitset.core.domain.social.FeedVisibility;
import jakarta.validation.constraints.NotNull;

public record FeedInput(
        String content,
        @NotNull FeedVisibility visibility,
        Boolean hideWeight,
        Boolean hideHeartRate
) {
}
