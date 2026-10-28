package com.fitset.admin.exercise.usecase.mapper;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toMap;

import com.fitset.admin.exercise.usecase.AdminGetExercisesUseCase.Output;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.MuscleRole;
import com.fitset.core.domain.exercise.equipment.EquipmentCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.infra.media.MediaProperties;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class AdminGetExercisesMapper {

    private AdminGetExercisesMapper() {
    }

    public static Output toOutput(
            List<Exercise> exercises,
            List<ExerciseMuscle> exerciseMuscles,
            List<MuscleCategory> muscles,
            List<EquipmentCategory> equipments,
            MediaProperties mediaProperties
    ) {
        Map<UUID, List<ExerciseMuscle>> musclesByExerciseId =
                exerciseMuscles.stream().collect(groupingBy(ExerciseMuscle::getExerciseId));
        Map<UUID, MuscleCategory> muscleById = muscles.stream().collect(toMap(MuscleCategory::getId, identity()));
        Map<UUID, EquipmentCategory> equipmentById =
                equipments.stream().collect(toMap(EquipmentCategory::getId, identity()));

        return new Output(exercises.stream()
                .map(exercise -> {
                    List<ExerciseMuscle> roles = musclesByExerciseId.getOrDefault(exercise.getId(), List.of());
                    EquipmentCategory equipment = requireNonNull(equipmentById.get(exercise.getEquipmentId()));
                    return new Output.Exercise(
                            exercise.getId(),
                            exercise.getName(),
                            exercise.getDifficulty(),
                            exercise.getExerciseType(),
                            roles.stream()
                                    .filter(exerciseMuscle -> exerciseMuscle.getRole() == MuscleRole.PRIMARY)
                                    .map(exerciseMuscle -> muscleById.get(exerciseMuscle.getMuscleId()))
                                    .map(muscle -> new Output.Exercise.Muscle(muscle.getId(), muscle.getName()))
                                    .toList(),
                            roles.stream()
                                    .filter(exerciseMuscle -> exerciseMuscle.getRole() == MuscleRole.SECONDARY)
                                    .map(exerciseMuscle -> muscleById.get(exerciseMuscle.getMuscleId()))
                                    .map(muscle -> new Output.Exercise.Muscle(muscle.getId(), muscle.getName()))
                                    .toList(),
                            new Output.Exercise.Equipment(
                                    equipment.getId(),
                                    equipment.getName(),
                                    mediaProperties.url(equipment.getThumbnailKey())),
                            mediaProperties.url(exercise.getThumbnailKey()),
                            mediaProperties.url(exercise.getVideoKey()));
                })
                .toList());
    }
}
