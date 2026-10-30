package com.fitset.admin.exercise;

import static java.util.stream.Collectors.toUnmodifiableSet;
import static java.util.stream.Stream.concat;

import com.fitset.core.domain.exercise.Difficulty;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.exercise.Instruction;
import com.fitset.core.domain.exercise.equipment.EquipmentCategoryRepository;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminUpdateExerciseUseCase {

    private final ExerciseRepository exerciseRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final EquipmentCategoryRepository equipmentCategoryRepository;

    public record Input(
            UUID exerciseId,
            String name,
            Difficulty difficulty,
            UUID equipmentId,
            List<UUID> primaryMuscleIds,
            List<UUID> secondaryMuscleIds,
            List<Instruction> instructions
    ) {

        public record Instruction(
                @NotNull Integer stepOrder,
                @NotBlank String content
        ) {
        }
    }

    @Transactional
    public void execute(Input input) {
        Exercise exercise = exerciseRepository.getById(input.exerciseId());

        equipmentCategoryRepository.verifyExistsById(input.equipmentId());
        Set<UUID> muscleIds = targetMuscleIdsOf(input.primaryMuscleIds(), input.secondaryMuscleIds());
        muscleCategoryRepository.verifyAllExistByIdIn(muscleIds);

        ExerciseMuscles exerciseMuscles = ExerciseMuscles.of(
                exercise.getId(), input.primaryMuscleIds(), input.secondaryMuscleIds());
        List<Instruction> instructions = toInstructions(input.instructions());
        exercise.update(input.name(), input.difficulty(), input.equipmentId(), instructions);

        exerciseRepository.save(exercise);
        exerciseMuscleRepository.deleteAllByExerciseId(exercise.getId());
        exerciseMuscleRepository.saveAll(exerciseMuscles);
    }

    private Set<UUID> targetMuscleIdsOf(List<UUID> primaryMuscleIds, List<UUID> secondaryMuscleIds) {
        return concat(primaryMuscleIds.stream(), secondaryMuscleIds.stream())
                .collect(toUnmodifiableSet());
    }

    private List<Instruction> toInstructions(List<Input.Instruction> instructions) {
        return instructions.stream()
                .map(instruction -> new Instruction(instruction.stepOrder(), instruction.content()))
                .toList();
    }
}
