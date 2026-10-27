package com.fitset.api.workout.usecase.input;

import com.fitset.core.domain.workout.HeartRateBar;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutHeartRate;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record HeartRateInput(
        @NotNull Integer averageBpm,
        @NotNull Integer maxBpm,
        @NotNull List<@Valid HeartRateBar> bars,
        @NotNull List<@NotNull Integer> zoneSeconds
) {

    public WorkoutHeartRate toHeartRate(Workout workout) {
        return new WorkoutHeartRate(workout, averageBpm, maxBpm, bars, zoneSeconds);
    }
}
