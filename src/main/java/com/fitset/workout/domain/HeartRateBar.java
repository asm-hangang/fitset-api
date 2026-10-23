package com.fitset.workout.domain;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record HeartRateBar(
        @NotNull @Positive Integer min,
        @NotNull @Positive Integer max
) {
}
