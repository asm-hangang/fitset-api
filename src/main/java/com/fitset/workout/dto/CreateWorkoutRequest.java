package com.fitset.workout.dto;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.workout.domain.NewWorkout;
import com.fitset.workout.domain.NewWorkout.NewWorkoutExercise;
import com.fitset.workout.domain.NewWorkout.NewWorkoutSet;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record CreateWorkoutRequest(
        UUID routineId,
        @NotNull Instant startedAt,
        @NotNull Instant endedAt,
        @NotNull @PositiveOrZero Integer activeDuration,
        @NotEmpty @Size(max = 100) @Valid List<InnerExerciseRequest> exercises
) {

    public Set<UUID> exerciseIds() {
        return exercises.stream().map(InnerExerciseRequest::exerciseId).collect(toUnmodifiableSet());
    }

    public NewWorkout toNewWorkout(UUID userId) {
        return new NewWorkout(userId, routineId, startedAt, endedAt, activeDuration,
                exercises.stream().map(InnerExerciseRequest::toNewWorkoutExercise).toList());
    }

    public record InnerExerciseRequest(
            @NotNull UUID exerciseId,
            @NotEmpty @Size(max = 100) @Valid List<InnerSetRequest> sets
    ) {

        NewWorkoutExercise toNewWorkoutExercise() {
            return new NewWorkoutExercise(exerciseId, sets.stream().map(InnerSetRequest::toNewWorkoutSet).toList());
        }
    }

    public record InnerSetRequest(
            @PositiveOrZero BigDecimal weight,
            @PositiveOrZero Integer reps,
            @PositiveOrZero Integer duration,
            @PositiveOrZero Integer rest
    ) {

        NewWorkoutSet toNewWorkoutSet() {
            return new NewWorkoutSet(
                    weight == null ? BigDecimal.ZERO : weight,
                    reps == null ? 0 : reps,
                    duration == null ? 0 : duration,
                    rest == null ? 0 : rest);
        }
    }
}
