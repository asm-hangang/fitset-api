package com.fitset.exercise.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise._config.MediaProperties;
import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.MuscleRole;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.Muscle;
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
            List<Exercise> exercises,
            List<ExerciseMuscle> exerciseMuscles,
            List<Muscle> muscles,
            List<Equipment> equipments,
            MediaProperties mediaProperties
    ) {
        Map<UUID, List<ExerciseMuscle>> musclesByExerciseId =
                exerciseMuscles.stream().collect(groupingBy(ExerciseMuscle::getExerciseId));
        Map<UUID, Muscle> muscleById = muscles.stream().collect(toMap(Muscle::getId, identity()));
        Map<UUID, Equipment> equipmentById =
                equipments.stream().collect(toMap(Equipment::getId, identity()));

        return exercises.stream()
                .map(exercise -> of(exercise,
                        musclesByExerciseId.getOrDefault(exercise.getId(), List.of()),
                        muscleById,
                        equipmentById.get(exercise.getEquipmentId()),
                        mediaProperties))
                .toList();
    }

    private static ExerciseResponse of(
            Exercise exercise,
            List<ExerciseMuscle> exerciseMuscles,
            Map<UUID, Muscle> muscleById,
            Equipment equipment,
            MediaProperties mediaProperties
    ) {
        return new ExerciseResponse(
                exercise.getId(),
                exercise.getName(),
                exercise.getDifficulty(),
                exercise.getExerciseType(),
                InnerMuscleResponse.ofRole(exerciseMuscles, MuscleRole.PRIMARY, muscleById),
                InnerMuscleResponse.ofRole(exerciseMuscles, MuscleRole.SECONDARY, muscleById),
                InnerEquipmentResponse.of(equipment, mediaProperties),
                mediaProperties.url(exercise.getThumbnailKey()),
                mediaProperties.url(exercise.getVideoKey()));
    }

    public record InnerMuscleResponse(
            UUID id,
            String name
    ) {

        static List<InnerMuscleResponse> ofRole(
                List<ExerciseMuscle> exerciseMuscles,
                MuscleRole role,
                Map<UUID, Muscle> muscleById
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

        static InnerEquipmentResponse of(Equipment equipment, MediaProperties mediaProperties) {
            return new InnerEquipmentResponse(equipment.getId(), equipment.getName(),
                    mediaProperties.url(equipment.getThumbnailKey()));
        }
    }
}
