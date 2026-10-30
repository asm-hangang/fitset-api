package com.fitset.api.workout.dto;

import com.fitset.core.domain.workout.Workout;
import java.util.UUID;

public record CreateWorkoutResponse(
        UUID workoutId
) {

    public static CreateWorkoutResponse from(Workout workout) {
        return new CreateWorkoutResponse(workout.getId());
    }
}
