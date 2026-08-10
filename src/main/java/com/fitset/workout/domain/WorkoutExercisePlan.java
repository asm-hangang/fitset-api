package com.fitset.workout.domain;

import java.util.List;
import java.util.UUID;

public record WorkoutExercisePlan(UUID exerciseId, List<WorkoutSetPlan> sets) {
}
