package com.fitset.workout.dto;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.domain.WorkoutExerciseSet;
import com.fitset.workout.domain.Workout;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record WorkoutCommitRequest(
        UUID routineId,
        @NotNull Instant startedAt,
        @NotNull Instant endedAt,
        @NotNull @PositiveOrZero Integer activeDuration,
        @NotEmpty @Size(max = 100) @Valid List<InnerExerciseRequest> exercises
) {

    public List<UUID> exerciseIds() {
        return exercises.stream().map(InnerExerciseRequest::exerciseId).distinct().toList();
    }

    public Workout toWorkout(UUID userId, Map<UUID, Exercise> exerciseById) {
        return new Workout(null, userId, routineId, startedAt, endedAt, activeDuration,
                exercises.stream().map(exercise -> exercise.toWorkoutExercise(exerciseById.get(exercise.exerciseId()))).toList());
    }

    public record InnerExerciseRequest(
            @NotNull UUID exerciseId,
            @NotEmpty @Size(max = 100) @Valid List<InnerSetRequest> sets
    ) {

        WorkoutExercise toWorkoutExercise(Exercise exercise) {
            return new WorkoutExercise(null, exercise, sets.stream().map(InnerSetRequest::toWorkoutExerciseSet).toList());
        }
    }

    // 생략된 측정값은 0 으로 채운다. 요청이 비워 둘 수 있다는 사실은 이 경계에서 끝난다.
    public record InnerSetRequest(
            @PositiveOrZero BigDecimal weight,
            @PositiveOrZero Integer reps,
            @PositiveOrZero Integer duration,
            @PositiveOrZero Integer rest
    ) {

        WorkoutExerciseSet toWorkoutExerciseSet() {
            return new WorkoutExerciseSet(
                    null,
                    weight == null ? BigDecimal.ZERO : weight,
                    reps == null ? 0 : reps,
                    duration == null ? 0 : duration,
                    rest == null ? 0 : rest);
        }
    }
}
