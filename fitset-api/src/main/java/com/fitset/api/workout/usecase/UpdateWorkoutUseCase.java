package com.fitset.api.workout.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.exercise.service.ExerciseService;
import com.fitset.api.routine.service.RoutineService;
import com.fitset.api.workout.service.WorkoutService;
import com.fitset.api.workout.usecase.input.ExerciseInput;
import com.fitset.core.domain.workout.Workout;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class UpdateWorkoutUseCase {

    private final WorkoutService workoutService;
    private final RoutineService routineService;
    private final ExerciseService exerciseService;

    public record Input(
            UUID loginUserId,
            UUID workoutId,
            UUID routineId,
            Instant startedAt,
            Instant endedAt,
            int activeDuration,
            List<ExerciseInput> exercises
    ) {

        Set<UUID> exerciseIds() {
            return exercises.stream().map(ExerciseInput::exerciseId).collect(toUnmodifiableSet());
        }

        Workout toWorkout(UUID userId, UUID clientId) {
            Workout workout = new Workout(userId, clientId, routineId, startedAt, endedAt, activeDuration);
            exercises.forEach(exercise -> exercise.addTo(workout));

            return workout;
        }
    }

    public void execute(Input input) {
        Workout workout = workoutService.getWorkout(input.loginUserId(), input.workoutId());
        routineService.verifyRoutineExists(input.routineId());
        exerciseService.verifyExercisesExist(input.exerciseIds());

        workout.replaceWith(input.toWorkout(workout.getUserId(), workout.getClientId()));
    }
}
