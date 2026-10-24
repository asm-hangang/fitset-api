package com.fitset.workout.usecase.output;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.workout.domain.WorkoutExercise;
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
