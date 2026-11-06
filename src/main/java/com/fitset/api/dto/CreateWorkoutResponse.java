package com.fitset.api.dto;

import com.fitset.domain.training.workout.domain.Workout;
import java.util.UUID;

public record CreateWorkoutResponse(
        UUID workoutId
) {

    public static CreateWorkoutResponse from(Workout workout) {
        return new CreateWorkoutResponse(workout.getId());
    }
}
