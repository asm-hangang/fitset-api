package com.fitset.workout.usecase.input;

import com.fitset.social.domain.FeedVisibility;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FeedInput(
        @Size(max = 500) String content,
        @NotNull FeedVisibility visibility,
        Boolean hideWeight,
        Boolean hideHeartRate
) {
}
