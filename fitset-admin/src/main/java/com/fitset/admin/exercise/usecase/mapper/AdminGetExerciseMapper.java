package com.fitset.admin.exercise.usecase.mapper;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.admin.exercise.usecase.AdminGetExerciseUseCase.Output;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.Instruction;
import com.fitset.core.domain.exercise.MuscleRole;
import com.fitset.core.domain.exercise.equipment.EquipmentCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.infra.media.MediaProperties;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class AdminGetExerciseMapper {

    private AdminGetExerciseMapper() {
    }

    public static Output toOutput(
            Exercise exercise,
            List<ExerciseMuscle> exerciseMuscles,
            List<MuscleCategory> muscles,
            EquipmentCategory equipment,
            MediaProperties mediaProperties
    ) {
        Map<UUID, MuscleCategory> muscleById = muscles.stream().collect(toMap(MuscleCategory::getId, identity()));

        return new Output(
                exercise.getId(),
                exercise.getName(),
                exercise.getDifficulty(),
                exercise.getExerciseType(),
                exerciseMuscles.stream()
                        .filter(exerciseMuscle -> exerciseMuscle.getRole() == MuscleRole.PRIMARY)
                        .map(exerciseMuscle -> muscleById.get(exerciseMuscle.getMuscleId()))
                        .map(muscle -> new Output.Muscle(muscle.getId(), muscle.getName()))
                        .toList(),
                exerciseMuscles.stream()
                        .filter(exerciseMuscle -> exerciseMuscle.getRole() == MuscleRole.SECONDARY)
                        .map(exerciseMuscle -> muscleById.get(exerciseMuscle.getMuscleId()))
                        .map(muscle -> new Output.Muscle(muscle.getId(), muscle.getName()))
                        .toList(),
                new Output.Equipment(equipment.getId(), equipment.getName(), mediaProperties.url(equipment.getThumbnailKey())),
                exercise.getInstructions().stream()
                        .sorted(Comparator.comparingInt(Instruction::stepOrder))
                        .map(instruction -> new Output.Instruction(instruction.stepOrder(), instruction.content()))
                        .toList(),
                mediaProperties.url(exercise.getThumbnailKey()),
                mediaProperties.url(exercise.getVideoKey()));
    }
}
