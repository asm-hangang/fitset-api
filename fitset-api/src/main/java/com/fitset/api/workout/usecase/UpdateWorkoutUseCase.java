package com.fitset.api.workout.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.workout.service.WorkoutOwnershipService;
import com.fitset.api.workout.usecase.input.ExerciseInput;
import com.fitset.core.domain.exercise.repository.ExerciseRepository;
import com.fitset.core.domain.routine.repository.RoutineRepository;
import com.fitset.core.domain.workout.Workout;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class UpdateWorkoutUseCase {

    private final WorkoutOwnershipService workoutOwnershipService;
    private final RoutineRepository routineRepository;
    private final ExerciseRepository exerciseRepository;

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
        Workout workout = workoutOwnershipService.getOwnedWorkout(input.loginUserId(), input.workoutId());
        Optional.ofNullable(input.routineId()).ifPresent(routineRepository::verifyExistsByIdAndDeletedAtIsNull);
        exerciseRepository.verifyAllExistByIdIn(input.exerciseIds());

        workout.replaceWith(input.toWorkout(workout.getUserId(), workout.getClientId()));
    }
}
