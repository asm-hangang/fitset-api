package com.fitset.exercise.dto;

import com.fitset.exercise.domain.Exercise;
import java.util.List;

public record ExerciseListResponse(List<ExerciseSummary> exercises) {

    public static ExerciseListResponse from(List<Exercise> exercises) {
        return new ExerciseListResponse(exercises.stream().map(ExerciseSummary::from).toList());
    }
}
