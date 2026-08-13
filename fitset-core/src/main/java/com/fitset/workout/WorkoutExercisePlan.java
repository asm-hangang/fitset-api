package com.fitset.workout;

import java.util.List;
import java.util.UUID;

public record WorkoutExercisePlan(
        UUID exerciseId,
        List<WorkoutSetPlan> sets
) {
}
