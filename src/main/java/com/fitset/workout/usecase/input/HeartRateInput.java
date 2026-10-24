package com.fitset.workout.usecase.input;

import com.fitset.workout.domain.HeartRateBar;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutHeartRate;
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
