package com.fitset.exercise.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.component.MediaUrlFactory;
import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.MuscleRole;
import com.fitset.exercise.entity.EquipmentEntity;
import com.fitset.exercise.entity.ExerciseEntity;
import com.fitset.exercise.entity.ExerciseMuscleEntity;
import com.fitset.exercise.entity.MuscleEntity;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ExerciseResponse(
        UUID id,
        String name,
        Difficulty difficulty,
        ExerciseType exerciseType,
        List<InnerMuscleResponse> primaryMuscles,
        List<InnerMuscleResponse> secondaryMuscles,
        InnerEquipmentResponse equipment,
        String thumbnailUrl,
        String videoUrl
) {

    public static List<ExerciseResponse> ofAll(
            List<ExerciseEntity> exercises,
            List<ExerciseMuscleEntity> exerciseMuscles,
            List<MuscleEntity> muscles,
            List<EquipmentEntity> equipments,
            MediaUrlFactory mediaUrlFactory
    ) {
        Map<UUID, List<ExerciseMuscleEntity>> musclesByExerciseId =
                exerciseMuscles.stream().collect(groupingBy(ExerciseMuscleEntity::getExerciseId));
        Map<UUID, MuscleEntity> muscleById = muscles.stream().collect(toMap(MuscleEntity::getId, identity()));
        Map<UUID, EquipmentEntity> equipmentById =
                equipments.stream().collect(toMap(EquipmentEntity::getId, identity()));

        return exercises.stream()
                .map(exercise -> of(exercise,
                        musclesByExerciseId.getOrDefault(exercise.getId(), List.of()),
                        muscleById,
                        equipmentById.get(exercise.getEquipmentId()),
                        mediaUrlFactory))
                .toList();
    }

    private static ExerciseResponse of(
            ExerciseEntity exercise,
            List<ExerciseMuscleEntity> exerciseMuscles,
            Map<UUID, MuscleEntity> muscleById,
            EquipmentEntity equipment,
            MediaUrlFactory mediaUrlFactory
    ) {
        return new ExerciseResponse(
                exercise.getId(),
                exercise.getName(),
                exercise.getDifficulty(),
                exercise.getExerciseType(),
                InnerMuscleResponse.ofRole(exerciseMuscles, MuscleRole.PRIMARY, muscleById),
                InnerMuscleResponse.ofRole(exerciseMuscles, MuscleRole.SECONDARY, muscleById),
                InnerEquipmentResponse.of(equipment, mediaUrlFactory),
                mediaUrlFactory.url(exercise.getThumbnailKey()),
                mediaUrlFactory.url(exercise.getVideoKey()));
    }

    public record InnerMuscleResponse(
            UUID id,
            String name
    ) {

        static List<InnerMuscleResponse> ofRole(
                List<ExerciseMuscleEntity> exerciseMuscles,
                MuscleRole role,
                Map<UUID, MuscleEntity> muscleById
        ) {
            return exerciseMuscles.stream()
                    .filter(exerciseMuscle -> exerciseMuscle.getRole() == role)
                    .map(exerciseMuscle -> muscleById.get(exerciseMuscle.getMuscleId()))
                    .map(muscle -> new InnerMuscleResponse(muscle.getId(), muscle.getName()))
                    .toList();
        }
    }

    public record InnerEquipmentResponse(
            UUID id,
            String name,
            String thumbnailUrl
    ) {

        static InnerEquipmentResponse of(EquipmentEntity equipment, MediaUrlFactory mediaUrlFactory) {
            return new InnerEquipmentResponse(equipment.getId(), equipment.getName(),
                    mediaUrlFactory.url(equipment.getThumbnailKey()));
        }
    }
}
