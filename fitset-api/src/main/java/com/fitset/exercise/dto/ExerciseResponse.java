package com.fitset.exercise.dto;

import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.domain.MuscleRole;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ExerciseResponse(
        UUID id,
        String name,
        String slug,
        Difficulty difficulty,
        ExerciseType exerciseType,
        List<InnerMuscleResponse> primaryMuscles,
        List<InnerMuscleResponse> secondaryMuscles,
        InnerEquipmentResponse equipment,
        String thumbnailUrl,
        String videoUrl) {

    public static ExerciseResponse from(
            Exercise exercise,
            Map<UUID, Muscle> muscles,
            Map<UUID, Equipment> equipments,
            MediaUrlFactory mediaUrlFactory) {
        return new ExerciseResponse(
                exercise.getId(),
                exercise.getName(),
                exercise.getSlug(),
                exercise.getDifficulty(),
                exercise.getExerciseType(),
                toMuscleRefs(exercise, MuscleRole.PRIMARY, muscles),
                toMuscleRefs(exercise, MuscleRole.SECONDARY, muscles),
                InnerEquipmentResponse.from(equipments.get(exercise.getEquipmentId()), mediaUrlFactory),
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
}
