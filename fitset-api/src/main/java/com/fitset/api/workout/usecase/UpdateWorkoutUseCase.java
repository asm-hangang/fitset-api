package com.fitset.api.workout.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.workout.service.WorkoutOwnershipService;
import com.fitset.api.workout.usecase.mapper.UpdateWorkoutMapper;
import com.fitset.core.domain.exercise.repository.ExerciseRepository;
import com.fitset.core.domain.routine.repository.RoutineRepository;
import com.fitset.core.domain.workout.Workout;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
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
            List<Exercise> exercises
    ) {

        public record Exercise(
                @NotNull UUID exerciseId,
                @NotEmpty @Valid List<Set> sets
        ) {

            public record Set(
                    BigDecimal weight,
                    Integer reps,
                    Integer duration,
                    Integer rest
            ) {
            }
        }
    }

    public void execute(Input input) {
        Workout workout = workoutOwnershipService.getOwnedWorkout(input.loginUserId(), input.workoutId());
        Optional.ofNullable(input.routineId()).ifPresent(routineRepository::verifyExistsByIdAndDeletedAtIsNull);
        Set<UUID> exerciseIds = input.exercises().stream().map(Input.Exercise::exerciseId).collect(toUnmodifiableSet());
        exerciseRepository.verifyAllExistByIdIn(exerciseIds);
        Workout replacement = UpdateWorkoutMapper.toWorkout(input, workout.getUserId(), workout.getClientId());

        workout.replaceWith(replacement);
    }
}
