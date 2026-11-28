package com.fitset.core.training.dto;

import com.fitset.core.training.domain.Workout;
import java.util.UUID;

public record CreateWorkoutResponse(
        UUID workoutId
) {

    public static CreateWorkoutResponse from(Workout workout) {
        return new CreateWorkoutResponse(workout.getId());
    }
}
