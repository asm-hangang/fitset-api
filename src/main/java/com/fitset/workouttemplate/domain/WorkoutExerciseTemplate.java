package com.fitset.workouttemplate.domain;

import java.util.List;
import java.util.UUID;

public record WorkoutExerciseTemplate(
        UUID id,
        UUID exerciseId,
        List<WorkoutExerciseSetTemplate> sets
) {
}
