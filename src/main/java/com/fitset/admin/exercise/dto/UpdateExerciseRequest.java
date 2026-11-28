package com.fitset.admin.exercise.dto;

import static java.util.stream.Collectors.toUnmodifiableSet;
import static java.util.stream.Stream.concat;

import com.fitset.core.exercise.domain.Difficulty;
import com.fitset.core.exercise.domain.Instruction;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record UpdateExerciseRequest(
        @NotBlank String name,
        @NotNull Difficulty difficulty,
        @NotNull UUID equipmentId,
        @NotEmpty List<@NotNull UUID> primaryMuscleIds,
        @NotNull List<@NotNull UUID> secondaryMuscleIds,
        @NotEmpty @Valid List<@NotNull InstructionRequest> instructions
) {

    public record InstructionRequest(
            @NotNull Integer stepOrder,
            @NotBlank String content
    ) {
    }

    public Set<UUID> targetMuscleIds() {
        return concat(primaryMuscleIds.stream(), secondaryMuscleIds.stream())
                .collect(toUnmodifiableSet());
    }

    public List<Instruction> toInstructions() {
        return instructions.stream()
                .map(instruction -> new Instruction(instruction.stepOrder(), instruction.content()))
                .toList();
    }
}
