package com.fitset.workout.domain;

import com.fitset.exercise.domain.Exercise;
import java.util.List;

public record WorkoutExercisePlan(Exercise exercise, List<WorkoutSetPlan> sets) {
}
