package com.fitset.admin.exercise.mapper;

import com.fitset.admin.exercise.AdminUpdateExerciseUseCase.Input;
import com.fitset.core.domain.exercise.Instruction;
import java.util.List;

public final class AdminUpdateExerciseMapper {

    private AdminUpdateExerciseMapper() {
    }

    public static List<Instruction> toInstructions(Input input) {
        return input.instructions().stream()
                .map(instruction -> new Instruction(instruction.stepOrder(), instruction.content()))
                .toList();
    }
}
