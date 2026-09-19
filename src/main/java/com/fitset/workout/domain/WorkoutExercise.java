package com.fitset.workout.domain;

import static java.util.Objects.requireNonNull;

import com.fitset.exercise.domain.Exercise;
import java.util.List;
import java.util.UUID;

public record WorkoutExercise(UUID id, Exercise exercise, List<WorkoutExerciseSet> sets) {

    public WorkoutExercise {
        requireNonNull(exercise);
        sets = List.copyOf(sets);
    }


    public UUID exerciseId() {
        return exercise.getId();
    }
}
