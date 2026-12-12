package com.fitset.core.exercise.domain;

import static java.util.stream.Collectors.toUnmodifiableSet;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record ExerciseMuscles(List<ExerciseMuscle> values) {

    public ExerciseMuscles {
        values = List.copyOf(values);
    }

    public static ExerciseMuscles from(Collection<Exercise> exercises) {
        return new ExerciseMuscles(exercises.stream()
                .flatMap(exercise -> exercise.getMuscles().stream())
                .toList());
    }

    public Set<UUID> muscleIds() {
        return values.stream().map(ExerciseMuscle::getMuscleId).collect(toUnmodifiableSet());
    }

    public List<ExerciseMuscle> ofExercise(UUID exerciseId) {
        return values.stream()
                .filter(exerciseMuscle -> exerciseMuscle.getExerciseId().equals(exerciseId))
                .toList();
    }

    public List<UUID> muscleIdsOf(UUID exerciseId, MuscleRole role) {
        return ofExercise(exerciseId).stream()
                .filter(exerciseMuscle -> exerciseMuscle.getRole() == role)
                .map(ExerciseMuscle::getMuscleId)
                .toList();
    }
}
