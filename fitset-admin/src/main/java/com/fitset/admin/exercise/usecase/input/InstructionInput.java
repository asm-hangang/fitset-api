package com.fitset.admin.exercise.usecase.input;

import com.fitset.core.domain.exercise.Instruction;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record InstructionInput(
        @NotNull Integer stepOrder,
        @NotBlank String content
) {

    public Instruction toInstruction() {
        return new Instruction(stepOrder, content);
    }
}
