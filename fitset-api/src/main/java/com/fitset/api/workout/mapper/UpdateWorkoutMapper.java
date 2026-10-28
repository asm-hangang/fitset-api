package com.fitset.api.workout.mapper;

import static java.util.Objects.requireNonNull;
import static java.util.stream.Collectors.toMap;

import com.fitset.api.workout.UpdateWorkoutUseCase.Input;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutExercise;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class UpdateWorkoutMapper {

    private UpdateWorkoutMapper() {
    }

    public static Workout toWorkout(Input input, UUID userId, UUID clientId, List<Exercise> exercises) {
        Workout workout = new Workout(userId, clientId, input.routineId(),
                input.startedAt(), input.endedAt(), input.activeDuration());
        Map<UUID, ExerciseType> exerciseTypeById = exercises.stream()
                .collect(toMap(Exercise::getId, Exercise::getExerciseType));
        for (Input.Exercise exercise : input.exercises()) {
            ExerciseType exerciseType = requireNonNull(exerciseTypeById.get(exercise.exerciseId()));
            WorkoutExercise added = workout.addExercise(exercise.exerciseId());
            exercise.sets().forEach(set -> added.addSet(
                    exerciseType, set.weight(), set.reps(), set.duration(), set.rest() == null ? 0 : set.rest()));
        }

        return workout;
    }
}
