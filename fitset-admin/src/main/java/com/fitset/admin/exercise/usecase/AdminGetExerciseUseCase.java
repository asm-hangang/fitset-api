package com.fitset.admin.exercise.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.domain.exercise.Difficulty;
import com.fitset.core.domain.exercise.EquipmentCategory;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.exercise.Instruction;
import com.fitset.core.infra.media.MediaProperties;
import com.fitset.core.domain.exercise.MuscleCategory;
import com.fitset.core.domain.exercise.MuscleRole;
import com.fitset.core.domain.exercise.repository.EquipmentCategoryRepository;
import com.fitset.core.domain.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.repository.ExerciseRepository;
import com.fitset.core.domain.exercise.repository.MuscleCategoryRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminGetExerciseUseCase {

    private final ExerciseRepository exerciseRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final EquipmentCategoryRepository equipmentCategoryRepository;
    private final MediaProperties mediaProperties;

    public record Input(
            UUID exerciseId
    ) {
    }

    public record Output(
            UUID id,
            String name,
            Difficulty difficulty,
            ExerciseType exerciseType,
            List<Muscle> primaryMuscles,
            List<Muscle> secondaryMuscles,
            Equipment equipment,
            List<Instruction> instructions,
            String thumbnailUrl,
            String videoUrl
    ) {

        public record Muscle(
                UUID id,
                String name
        ) {
        }

        public record Equipment(
                UUID id,
                String name,
                String thumbnailUrl
        ) {
        }

        public record Instruction(
                int stepOrder,
                String content
        ) {
        }
    }

    public Output execute(Input input) {
        Exercise exercise = exerciseRepository.getById(input.exerciseId());
        EquipmentCategory equipment = equipmentCategoryRepository.getById(exercise.getEquipmentId());
        List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(List.of(input.exerciseId()));
        Map<UUID, MuscleCategory> muscleById = muscleCategoryRepository.findAllByIdIn(
                        exerciseMuscles.stream().map(ExerciseMuscle::getMuscleId).collect(toUnmodifiableSet()))
                .stream()
                .collect(toMap(MuscleCategory::getId, identity()));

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
