package com.fitset.core.training.dto;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.training.domain.Routine;
import com.fitset.core.training.domain.RoutineExercise;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record CreateRoutineRequest(
        @NotNull UUID clientId,
        @NotBlank String name,
        @Nullable Boolean isAiGenerated,
        @NotEmpty @Valid List<@NotNull ExerciseRequest> exercises
) {

    public record ExerciseRequest(
            @NotNull UUID exerciseId,
            @NotEmpty @Valid List<@NotNull SetRequest> sets
    ) {
    }

    public record SetRequest(
            @Nullable BigDecimal defaultWeight,
            @Nullable Integer targetReps,
            @Nullable Integer targetDuration
    ) {
    }

    public Set<UUID> exerciseIds() {
        return exercises.stream().map(ExerciseRequest::exerciseId).collect(toUnmodifiableSet());
    }

    public Routine toRoutine(UUID userId) {
        Routine routine = new Routine(userId, clientId, name, Boolean.TRUE.equals(isAiGenerated));
        for (ExerciseRequest exercise : exercises) {
            RoutineExercise added = routine.addExercise(exercise.exerciseId());
            exercise.sets().forEach(set -> added.addSet(
                    set.defaultWeight() == null ? BigDecimal.ZERO : set.defaultWeight(),
                    set.targetReps() == null ? 0 : set.targetReps(),
                    set.targetDuration() == null ? 0 : set.targetDuration()));
        }

        return routine;
    }
}
