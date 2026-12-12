package com.fitset.core.training.dto;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.training.domain.Routine;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record UpdateRoutineRequest(
        @NotBlank String name,
        @Nullable Boolean isAiGenerated,
        @NotEmpty @Valid List<@NotNull RoutineExerciseRequest> exercises) {

    public Set<UUID> exerciseIds() {
        return exercises.stream().map(RoutineExerciseRequest::exerciseId).collect(toUnmodifiableSet());
    }

    public void applyTo(Routine routine) {
        routine.reset(name, Boolean.TRUE.equals(isAiGenerated), this.exercises.size());
        RoutineExerciseRequest.addTo(routine, exercises);
    }
}
