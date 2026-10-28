package com.fitset.admin.exercise.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;
import static java.util.stream.Stream.concat;

import com.fitset.admin.exercise.usecase.mapper.AdminUpdateExerciseMapper;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.Difficulty;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.exercise.Instruction;
import com.fitset.core.domain.exercise.repository.EquipmentCategoryRepository;
import com.fitset.core.domain.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.repository.ExerciseRepository;
import com.fitset.core.domain.exercise.repository.MuscleCategoryRepository;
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
@Transactional
public class AdminUpdateExerciseUseCase {

    private final ExerciseRepository exerciseRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final EquipmentCategoryRepository equipmentCategoryRepository;

    public record Input(
            UUID exerciseId,
            String name,
            Difficulty difficulty,
            ExerciseType exerciseType,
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

    public void execute(Input input) {
        Exercise exercise = exerciseRepository.getById(input.exerciseId());
        if (!equipmentCategoryRepository.existsById(input.equipmentId())) {
            throw new FitsetClientErrorException(ClientErrorCode.EQUIPMENT_NOT_FOUND);
        }
        Set<UUID> muscleIds = concat(input.primaryMuscleIds().stream(), input.secondaryMuscleIds().stream())
                .collect(toUnmodifiableSet());
        if (muscleCategoryRepository.countByIdIn(muscleIds) != muscleIds.size()) {
            throw new FitsetClientErrorException(ClientErrorCode.MUSCLE_NOT_FOUND);
        }
        List<ExerciseMuscle> exerciseMuscles = ExerciseMuscle.of(
                exercise.getId(), input.primaryMuscleIds(), input.secondaryMuscleIds());
        List<Instruction> instructions = AdminUpdateExerciseMapper.toInstructions(input);
        exercise.update(input.name(), input.difficulty(), input.exerciseType(), input.equipmentId(),
                instructions);

        exerciseRepository.save(exercise);
        exerciseMuscleRepository.deleteAllByExerciseId(exercise.getId());
        exerciseMuscleRepository.saveAll(exerciseMuscles);
    }
}
