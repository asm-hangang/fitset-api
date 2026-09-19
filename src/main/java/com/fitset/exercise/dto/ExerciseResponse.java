package com.fitset.exercise.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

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
        Difficulty difficulty,
        ExerciseType exerciseType,
        List<InnerMuscleResponse> primaryMuscles,
        List<InnerMuscleResponse> secondaryMuscles,
        InnerEquipmentResponse equipment,
        String thumbnailUrl,
        String videoUrl
) {

    public static List<ExerciseResponse> of(
            List<Exercise> exercises,
            List<Muscle> muscles,
            List<Equipment> equipments
    ) {
        Map<UUID, Muscle> muscleById = muscles.stream().collect(toMap(Muscle::id, identity()));
        Map<UUID, Equipment> equipmentById = equipments.stream().collect(toMap(Equipment::id, identity()));

        return exercises.stream()
                .map(exercise -> of(exercise, muscleById, equipmentById.get(exercise.equipmentId())))
                .toList();
    }

    private static ExerciseResponse of(
            Exercise exercise,
            Map<UUID, Muscle> muscles,
            Equipment equipment
    ) {
        return new ExerciseResponse(
                exercise.id(),
                exercise.name(),
                exercise.difficulty(),
                exercise.exerciseType(),
                toMuscleRefs(exercise, MuscleRole.PRIMARY, muscles),
                toMuscleRefs(exercise, MuscleRole.SECONDARY, muscles),
                InnerEquipmentResponse.from(equipment),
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
}
