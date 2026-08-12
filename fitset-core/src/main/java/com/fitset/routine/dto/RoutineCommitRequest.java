package com.fitset.routine.dto;

import com.fitset.routine.domain.RoutineExercisePlan;
import com.fitset.routine.domain.RoutineSetPlan;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record RoutineCommitRequest(
        @NotBlank String name,
        Boolean isAiGenerated,
        @NotEmpty @Size(max = 100) @Valid List<InnerExerciseRequest> exercises) {

    public List<UUID> exerciseIds() {
        return exercises.stream().map(InnerExerciseRequest::exerciseId).distinct().toList();
    }

    public List<RoutineExercisePlan> toPlans() {
        return exercises.stream()
                .map(exercise -> new RoutineExercisePlan(
                        exercise.exerciseId(),
                        exercise.sets().stream()
                                .map(set -> new RoutineSetPlan(
                                        set.defaultWeight(), set.targetReps(), set.targetDurationSeconds()))
                                .toList()))
                .toList();
    }

    public record InnerExerciseRequest(
            @NotNull UUID exerciseId,
            @NotEmpty @Size(max = 100) @Valid List<InnerSetRequest> sets) {
    }

    public record InnerSetRequest(
            BigDecimal defaultWeight,
            Integer targetReps,
            Integer targetDurationSeconds) {
    }
}
