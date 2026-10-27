package com.fitset.api.routine.usecase.output;

import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.routine.RoutineExercise;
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

    public static ExerciseOutput of(RoutineExercise routineExercise, Exercise exercise) {
        return new ExerciseOutput(
                routineExercise.getId(),
                exercise.getId(),
                exercise.getName(),
                exercise.getExerciseType(),
                routineExercise.getSortOrder(),
                routineExercise.getSets().stream().map(SetOutput::of).toList());
    }
}
