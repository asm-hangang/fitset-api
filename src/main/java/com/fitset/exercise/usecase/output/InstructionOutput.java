package com.fitset.exercise.usecase.output;

import com.fitset.exercise.domain.Instruction;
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
