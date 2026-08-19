package com.fitset.exercise.domain;

import java.util.List;
import java.util.UUID;

public record SimilarExercise(
        Exercise exercise,
        int score,
        List<UUID> sharedPrimaryMuscleIds
) {
}
