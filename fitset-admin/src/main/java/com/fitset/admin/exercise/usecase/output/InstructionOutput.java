package com.fitset.admin.exercise.usecase.output;

import com.fitset.core.domain.exercise.Instruction;
import java.util.Comparator;
import java.util.List;

public record InstructionOutput(
        int stepOrder,
        String content
) {

    public static List<InstructionOutput> ofAll(List<Instruction> instructions) {
        return instructions.stream()
                .sorted(Comparator.comparingInt(Instruction::stepOrder))
                .map(instruction -> new InstructionOutput(instruction.stepOrder(), instruction.content()))
                .toList();
    }
}
