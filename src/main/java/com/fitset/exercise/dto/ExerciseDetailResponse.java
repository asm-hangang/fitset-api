package com.fitset.exercise.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.Instruction;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.domain.MuscleRole;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ExerciseDetailResponse(
        UUID id,
        String name,
        Difficulty difficulty,
        ExerciseType exerciseType,
        List<InnerMuscleResponse> primaryMuscles,
        List<InnerMuscleResponse> secondaryMuscles,
        InnerEquipmentResponse equipment,
        List<InnerInstructionResponse> instructions,
        String thumbnailUrl,
        String videoUrl
) {

    public static ExerciseDetailResponse of(
            Exercise exercise,
            List<Muscle> muscles,
            Equipment equipment
    ) {
        return of(exercise, muscles.stream().collect(toMap(Muscle::id, identity())), equipment);
    }

    private static ExerciseDetailResponse of(
            Exercise exercise,
            Map<UUID, Muscle> muscles,
            Equipment equipment
    ) {
        return new ExerciseDetailResponse(
                exercise.id(),
                exercise.name(),
                exercise.difficulty(),
                exercise.exerciseType(),
                toMuscleRefs(exercise, MuscleRole.PRIMARY, muscles),
                toMuscleRefs(exercise, MuscleRole.SECONDARY, muscles),
                InnerEquipmentResponse.from(equipment),
                toInstructions(exercise),
                exercise.thumbnailUrl(),
                exercise.videoUrl());
    }

    private static List<InnerMuscleResponse> toMuscleRefs(
            Exercise exercise,
            MuscleRole role,
            Map<UUID, Muscle> muscles
    ) {
        return exercise.muscleIdsOf(role).stream()
                .map(muscles::get)
                .map(InnerMuscleResponse::from)
                .toList();
    }

    private static List<InnerInstructionResponse> toInstructions(Exercise exercise) {
        return exercise.instructions().stream()
                .sorted(Comparator.comparingInt(Instruction::stepOrder))
                .map(InnerInstructionResponse::from)
                .toList();
    }

    public record InnerMuscleResponse(
            UUID id,
            String name
    ) {

        public static InnerMuscleResponse from(Muscle muscle) {
            return new InnerMuscleResponse(muscle.id(), muscle.name());
        }
    }

    public record InnerEquipmentResponse(
            UUID id,
            String name,
            String thumbnailUrl
    ) {

        public static InnerEquipmentResponse from(Equipment equipment) {
            return new InnerEquipmentResponse(equipment.id(), equipment.name(), equipment.thumbnailUrl());
        }
    }

    public record InnerInstructionResponse(
            int stepOrder,
            String content
    ) {

        public static InnerInstructionResponse from(Instruction instruction) {
            return new InnerInstructionResponse(instruction.stepOrder(), instruction.content());
        }
    }
}
