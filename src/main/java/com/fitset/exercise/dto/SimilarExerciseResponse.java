package com.fitset.exercise.dto;

import com.fitset.exercise.domain.Exercise;
import java.util.UUID;

public record SimilarExerciseResponse(
        UUID id,
        String slug,
        String name
) {

    public static SimilarExerciseResponse from(Exercise exercise) {
        return new SimilarExerciseResponse(exercise.getId(), exercise.getSlug(), exercise.getName());
    }
}
