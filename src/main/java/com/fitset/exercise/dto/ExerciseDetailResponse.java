package com.fitset.exercise.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.component.MediaUrlFactory;
import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.Instruction;
import com.fitset.exercise.domain.MuscleRole;
import com.fitset.exercise.dto.ExerciseResponse.InnerEquipmentResponse;
import com.fitset.exercise.dto.ExerciseResponse.InnerMuscleResponse;
import com.fitset.exercise.entity.EquipmentEntity;
import com.fitset.exercise.entity.ExerciseEntity;
import com.fitset.exercise.entity.ExerciseMuscleEntity;
import com.fitset.exercise.entity.MuscleEntity;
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
            ExerciseEntity exercise,
            List<ExerciseMuscleEntity> exerciseMuscles,
            List<MuscleEntity> muscles,
            EquipmentEntity equipment,
            MediaUrlFactory mediaUrlFactory
    ) {
        Map<UUID, MuscleEntity> muscleById = muscles.stream().collect(toMap(MuscleEntity::getId, identity()));

        return new ExerciseDetailResponse(
                exercise.getId(),
                exercise.getName(),
                exercise.getDifficulty(),
                exercise.getExerciseType(),
                InnerMuscleResponse.ofRole(exerciseMuscles, MuscleRole.PRIMARY, muscleById),
                InnerMuscleResponse.ofRole(exerciseMuscles, MuscleRole.SECONDARY, muscleById),
                InnerEquipmentResponse.of(equipment, mediaUrlFactory),
                InnerInstructionResponse.ofAll(exercise.getInstructions()),
                mediaUrlFactory.url(exercise.getThumbnailKey()),
                mediaUrlFactory.url(exercise.getVideoKey()));
    }

    public record InnerInstructionResponse(
            int stepOrder,
            String content
    ) {

        static List<InnerInstructionResponse> ofAll(List<Instruction> instructions) {
            return instructions.stream()
                    .sorted(Comparator.comparingInt(Instruction::stepOrder))
                    .map(instruction ->
                            new InnerInstructionResponse(instruction.stepOrder(), instruction.content()))
                    .toList();
        }
    }
}
