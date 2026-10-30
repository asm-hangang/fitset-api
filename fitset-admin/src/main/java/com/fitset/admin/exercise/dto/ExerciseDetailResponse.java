package com.fitset.admin.exercise.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.exercise.Difficulty;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.exercise.Instruction;
import com.fitset.core.domain.exercise.MuscleRole;
import com.fitset.core.domain.exercise.equipment.EquipmentCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.infra.media.MediaProperties;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ExerciseDetailResponse(
        UUID id,
        String name,
        Difficulty difficulty,
        ExerciseType exerciseType,
        List<MuscleResponse> primaryMuscles,
        List<MuscleResponse> secondaryMuscles,
        EquipmentResponse equipment,
        List<InstructionResponse> instructions,
        String thumbnailUrl,
        String videoUrl
) {

    public record MuscleResponse(
            UUID id,
            String name
    ) {
    }

    public record EquipmentResponse(
            UUID id,
            String name,
            String thumbnailUrl
    ) {
    }

    public record InstructionResponse(
            int stepOrder,
            String content
    ) {
    }

    public static ExerciseDetailResponse of(
            Exercise exercise,
            ExerciseMuscles exerciseMuscles,
            List<MuscleCategory> muscles,
            EquipmentCategory equipment,
            MediaProperties mediaProperties
    ) {
        Map<UUID, MuscleCategory> muscleById = muscles.stream().collect(toMap(MuscleCategory::getId, identity()));

        return new ExerciseDetailResponse(
                exercise.getId(),
                exercise.getName(),
                exercise.getDifficulty(),
                exercise.getExerciseType(),
                toMuscles(exerciseMuscles.muscleIdsOf(exercise.getId(), MuscleRole.PRIMARY), muscleById),
                toMuscles(exerciseMuscles.muscleIdsOf(exercise.getId(), MuscleRole.SECONDARY), muscleById),
                new EquipmentResponse(
                        equipment.getId(), equipment.getName(), mediaProperties.url(equipment.getThumbnailKey())),
                exercise.getInstructions().stream()
                        .sorted(Comparator.comparingInt(Instruction::stepOrder))
                        .map(instruction -> new InstructionResponse(instruction.stepOrder(), instruction.content()))
                        .toList(),
                mediaProperties.url(exercise.getThumbnailKey()),
                mediaProperties.url(exercise.getVideoKey()));
    }

    private static List<MuscleResponse> toMuscles(List<UUID> muscleIds, Map<UUID, MuscleCategory> muscleById) {
        return muscleIds.stream()
                .map(muscleById::get)
                .map(muscle -> new MuscleResponse(muscle.getId(), muscle.getName()))
                .toList();
    }
}
