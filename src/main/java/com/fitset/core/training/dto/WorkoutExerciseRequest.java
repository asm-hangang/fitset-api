package com.fitset.core.training.dto;

import com.fitset.core.exercise.domain.Exercises;
import com.fitset.core.training.domain.WorkoutExercise;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record WorkoutExerciseRequest(@NotNull UUID exerciseId, @NotEmpty @Valid List<@NotNull SetRequest> sets) {

    public record SetRequest(
            @Nullable BigDecimal weight, @Nullable Integer reps, @Nullable Integer duration, @Nullable Integer rest) {}

    static List<WorkoutExercise.Spec> toSpecs(List<WorkoutExerciseRequest> entries, Exercises exercises) {
        return entries.stream()
                .map(entry -> new WorkoutExercise.Spec(
                        entry.exerciseId(),
                        exercises.typeOf(entry.exerciseId()),
                        entry.sets().stream()
                                .map(set -> new WorkoutExercise.SetSpec(
                                        set.weight(), set.reps(), set.duration(), set.rest() == null ? 0 : set.rest()))
                                .toList()))
                .toList();
    }
}
