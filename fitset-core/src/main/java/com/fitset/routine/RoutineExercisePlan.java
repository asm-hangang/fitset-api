package com.fitset.routine;

import java.util.List;
import java.util.UUID;

public record RoutineExercisePlan(
        UUID exerciseId,
        List<RoutineSetPlan> sets
) {
}
