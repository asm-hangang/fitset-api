package com.fitset.api.workout.usecase.mapper;

import com.fitset.api.workout.usecase.UpdateWorkoutUseCase.Input;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutExercise;
import java.util.UUID;

public final class UpdateWorkoutMapper {

    private UpdateWorkoutMapper() {
    }

    public static Workout toWorkout(Input input, UUID userId, UUID clientId) {
        Workout workout = new Workout(userId, clientId, input.routineId(),
                input.startedAt(), input.endedAt(), input.activeDuration());
        for (Input.Exercise exercise : input.exercises()) {
            WorkoutExercise added = workout.addExercise(exercise.exerciseId());
            exercise.sets().forEach(set -> added.addSet(
                    set.weight(), set.reps(), set.duration(), set.rest() == null ? 0 : set.rest()));
        }

        return workout;
    }
}
