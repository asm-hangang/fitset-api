package com.fitset.api.workout.usecase.output;

import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.workout.WorkoutExercise;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record ExerciseOutput(
        UUID id,
        UUID exerciseId,
        String exerciseName,
        ExerciseType exerciseType,
        int sortOrder,
        List<SetOutput> sets
) {

    public static ExerciseOutput of(
            WorkoutExercise workoutExercise,
            Exercise exercise,
            Set<UUID> personalRecordSetIds,
            boolean weightHidden
    ) {
        return new ExerciseOutput(
                workoutExercise.getId(),
                exercise.getId(),
                exercise.getName(),
                exercise.getExerciseType(),
                workoutExercise.getSortOrder(),
                workoutExercise.getSets().stream()
                        .map(set -> SetOutput.of(set, personalRecordSetIds.contains(set.getId()), weightHidden))
                        .toList());
    }
}
