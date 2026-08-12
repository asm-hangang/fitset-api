package com.fitset.exercise.dto;

import com.fitset.exercise.MediaUrlFactory;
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
        String slug,
        Difficulty difficulty,
        ExerciseType exerciseType,
        List<InnerMuscleResponse> primaryMuscles,
        List<InnerMuscleResponse> secondaryMuscles,
        InnerEquipmentResponse equipment,
        List<InnerInstructionResponse> instructions,
        String thumbnailUrl,
        String videoUrl) {

    public static ExerciseDetailResponse from(
            Exercise exercise,
            Map<UUID, Muscle> muscles,
            Map<UUID, Equipment> equipments,
            MediaUrlFactory mediaUrlFactory) {
        return new ExerciseDetailResponse(
                exercise.getId(),
                exercise.getName(),
                exercise.getSlug(),
                exercise.getDifficulty(),
                exercise.getExerciseType(),
                toMuscleRefs(exercise, MuscleRole.PRIMARY, muscles),
                toMuscleRefs(exercise, MuscleRole.SECONDARY, muscles),
                InnerEquipmentResponse.from(equipments.get(exercise.getEquipmentId()), mediaUrlFactory),
                toInstructions(exercise),
                mediaUrlFactory.exerciseThumbnailUrl(exercise.getSlug()),
                mediaUrlFactory.exerciseVideoUrl(exercise.getSlug()));
    }

    private static List<InnerMuscleResponse> toMuscleRefs(
            Exercise exercise, MuscleRole role, Map<UUID, Muscle> muscles) {
        return exercise.muscleIdsOf(role).stream()
                .map(muscles::get)
                .map(InnerMuscleResponse::from)
                .toList();
    }

    private static List<InnerInstructionResponse> toInstructions(Exercise exercise) {
        return exercise.getInstructions().stream()
                .sorted(Comparator.comparingInt(Instruction::stepOrder))
                .map(InnerInstructionResponse::from)
                .toList();
    }

    public record InnerMuscleResponse(UUID id, String name) {

        public static InnerMuscleResponse from(Muscle muscle) {
            return new InnerMuscleResponse(muscle.getId(), muscle.getName());
        }
    }

    public record InnerEquipmentResponse(UUID id, String name, String thumbnailUrl) {

        public static InnerEquipmentResponse from(Equipment equipment, MediaUrlFactory mediaUrlFactory) {
            return new InnerEquipmentResponse(
                    equipment.getId(), equipment.getName(), mediaUrlFactory.equipmentThumbnailUrl(equipment.getSlug()));
        }
    }

    public record InnerInstructionResponse(int stepOrder, String content) {

        public static InnerInstructionResponse from(Instruction instruction) {
            return new InnerInstructionResponse(instruction.stepOrder(), instruction.content());
        }
    }
}
