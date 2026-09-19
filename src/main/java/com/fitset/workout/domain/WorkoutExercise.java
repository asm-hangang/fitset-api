package com.fitset.workout.domain;

import java.util.List;
import java.util.UUID;

public record WorkoutExercise(
        UUID id,
        UUID exerciseId,
        List<WorkoutExerciseSet> sets
) {
}
