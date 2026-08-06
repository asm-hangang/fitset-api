package com.fitset.workout.dto;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.domain.WorkoutExercisePlan;
import com.fitset.workout.domain.WorkoutSetPlan;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

public record WorkoutCommitRequest(
        UUID routineId,
        @NotNull Instant startedAt,
        @NotNull Instant endedAt,
        @NotNull Integer activeDurationSeconds,
        @NotEmpty @Size(max = 100) @Valid List<InnerExerciseRequest> exercises) {

    public List<WorkoutExercisePlan> toPlans(Function<UUID, Exercise> exerciseResolver) {
        return exercises.stream()
                .map(exercise -> new WorkoutExercisePlan(
                        exerciseResolver.apply(exercise.exerciseId()),
                        exercise.sets().stream()
                                .map(set -> new WorkoutSetPlan(
                                        set.weight(), set.reps(), set.durationSeconds(), set.restSeconds()))
                                .toList()))
                .toList();
    }

    public record InnerExerciseRequest(
            @NotNull UUID exerciseId,
            @NotEmpty @Size(max = 100) @Valid List<InnerSetRequest> sets) {
    }

    public record InnerSetRequest(
            BigDecimal weight,
            Integer reps,
            Integer durationSeconds,
            Integer restSeconds) {
    }
}
