package com.fitset.admin.exercise.controller.dto;

import com.fitset.admin.exercise.usecase.AdminUpdateExerciseUseCase;
import com.fitset.core.domain.exercise.Difficulty;
import com.fitset.core.domain.exercise.ExerciseType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record UpdateExerciseRequest(
        @NotBlank String name,
        @NotNull Difficulty difficulty,
        @NotNull ExerciseType exerciseType,
        @NotNull UUID equipmentId,
        @NotNull List<@NotNull UUID> primaryMuscleIds,
        @NotNull List<@NotNull UUID> secondaryMuscleIds,
        @NotEmpty @Valid List<AdminUpdateExerciseUseCase.Input.@NotNull Instruction> instructions
) {

    public AdminUpdateExerciseUseCase.Input toInput(UUID exerciseId) {
        return new AdminUpdateExerciseUseCase.Input(exerciseId, name, difficulty, exerciseType, equipmentId,
                primaryMuscleIds, secondaryMuscleIds, instructions);
    }
}
