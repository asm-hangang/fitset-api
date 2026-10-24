package com.fitset.routine.usecase;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.routine.domain.RoutineExercise;
import java.util.List;
import java.util.UUID;

public record ExerciseOutput(
        UUID id,
        UUID exerciseId,
        String exerciseName,
        ExerciseType exerciseType,
        int sortOrder,
        List<SetOutput> sets
) {

    static ExerciseOutput of(RoutineExercise routineExercise, Exercise exercise) {
        return new ExerciseOutput(
                routineExercise.getId(),
                exercise.getId(),
                exercise.getName(),
                exercise.getExerciseType(),
                routineExercise.getSortOrder(),
                routineExercise.getSets().stream().map(SetOutput::of).toList());
    }
}
