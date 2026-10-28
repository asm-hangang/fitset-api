package com.fitset.api.workout;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.workout.mapper.UpdateWorkoutMapper;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.routine.RoutineRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class UpdateWorkoutUseCase {

    private final WorkoutRepository workoutRepository;
    private final RoutineRepository routineRepository;
    private final ExerciseRepository exerciseRepository;

    public record Input(
            UUID loginUserId,
            UUID workoutId,
            @Nullable UUID routineId,
            Instant startedAt,
            Instant endedAt,
            int activeDuration,
            List<Exercise> exercises
    ) {

        public record Exercise(
                @NotNull UUID exerciseId,
                @NotEmpty @Valid List<@NotNull Set> sets
        ) {

            public record Set(
                    @Nullable BigDecimal weight,
                    @Nullable Integer reps,
                    @Nullable Integer duration,
                    @Nullable Integer rest
            ) {
            }
        }
    }

    @Transactional
    public void execute(Input input) {
        Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(input.workoutId());
        workout.verifyOwner(input.loginUserId());

        verifyLinkedRoutineExists(input.routineId());
        Set<UUID> exerciseIds = exerciseIdsOf(input.exercises());
        List<Exercise> exercises = exerciseRepository.getAllByIdIn(exerciseIds);

        Workout replacement = UpdateWorkoutMapper.toWorkout(
                input, workout.getUserId(), workout.getClientId(), exercises);

        workout.replaceWith(replacement);
    }

    private void verifyLinkedRoutineExists(@Nullable UUID routineId) {
        if (routineId != null) {
            routineRepository.verifyExistsByIdAndDeletedAtIsNull(routineId);
        }
    }

    private Set<UUID> exerciseIdsOf(List<Input.Exercise> exercises) {
        return exercises.stream().map(Input.Exercise::exerciseId).collect(toUnmodifiableSet());
    }
}
