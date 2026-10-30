package com.fitset.api.exercise.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.exercise.Difficulty;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.exercise.MuscleRole;
import com.fitset.core.domain.exercise.equipment.EquipmentCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.infra.media.MediaProperties;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ExerciseListResponse(
        List<ExerciseResponse> items
) {

    public record ExerciseResponse(
            UUID id,
            String name,
            Difficulty difficulty,
            ExerciseType exerciseType,
            List<MuscleResponse> primaryMuscles,
            List<MuscleResponse> secondaryMuscles,
            EquipmentResponse equipment,
            String thumbnailUrl,
            String videoUrl
    ) {
    }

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

    public static ExerciseListResponse of(
            List<Exercise> exercises,
            ExerciseMuscles exerciseMuscles,
            List<MuscleCategory> muscles,
            List<EquipmentCategory> equipments,
            MediaProperties mediaProperties
    ) {
        Map<UUID, MuscleCategory> muscleById = muscles.stream().collect(toMap(MuscleCategory::getId, identity()));
        Map<UUID, EquipmentCategory> equipmentById =
                equipments.stream().collect(toMap(EquipmentCategory::getId, identity()));

        return new ExerciseListResponse(exercises.stream()
                .map(exercise -> toExercise(
                        exercise,
                        exerciseMuscles,
                        muscleById,
                        requireNonNull(equipmentById.get(exercise.getEquipmentId())),
                        mediaProperties))
                .toList());
    }

    private static ExerciseResponse toExercise(
            Exercise exercise,
            ExerciseMuscles exerciseMuscles,
            Map<UUID, MuscleCategory> muscleById,
            EquipmentCategory equipment,
            MediaProperties mediaProperties
    ) {
        return new ExerciseResponse(
                exercise.getId(),
                exercise.getName(),
                exercise.getDifficulty(),
                exercise.getExerciseType(),
                toMuscles(exerciseMuscles.muscleIdsOf(exercise.getId(), MuscleRole.PRIMARY), muscleById),
                toMuscles(exerciseMuscles.muscleIdsOf(exercise.getId(), MuscleRole.SECONDARY), muscleById),
                new EquipmentResponse(
                        equipment.getId(),
                        equipment.getName(),
                        mediaProperties.url(equipment.getThumbnailKey())),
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
