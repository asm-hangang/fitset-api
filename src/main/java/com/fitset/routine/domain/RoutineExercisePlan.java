package com.fitset.routine.domain;

import com.fitset.exercise.domain.Exercise;
import java.util.List;

public record RoutineExercisePlan(Exercise exercise, List<RoutineSetPlan> sets) {
}
