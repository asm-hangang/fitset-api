package com.fitset.core.training.dto;

import com.fitset.core.training.domain.RoutineExercise;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record RoutineExerciseRequest(@NotNull UUID exerciseId, @NotEmpty @Valid List<@NotNull SetRequest> sets) {

    public record SetRequest(
            @Nullable BigDecimal defaultWeight, @Nullable Integer targetReps, @Nullable Integer targetDuration) {}

    static List<RoutineExercise.Spec> toSpecs(List<RoutineExerciseRequest> entries) {
        return entries.stream()
                .map(entry -> new RoutineExercise.Spec(
                        entry.exerciseId(),
                        entry.sets().stream()
                                .map(set -> new RoutineExercise.SetSpec(
                                        set.defaultWeight() == null ? BigDecimal.ZERO : set.defaultWeight(),
                                        set.targetReps() == null ? 0 : set.targetReps(),
                                        set.targetDuration() == null ? 0 : set.targetDuration()))
                                .toList()))
                .toList();
    }
}
