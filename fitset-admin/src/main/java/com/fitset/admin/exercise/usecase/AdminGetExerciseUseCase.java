package com.fitset.admin.exercise.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.admin.exercise.usecase.mapper.AdminGetExerciseMapper;
import com.fitset.core.domain.exercise.Difficulty;
import com.fitset.core.domain.exercise.EquipmentCategory;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.exercise.Instruction;
import com.fitset.core.infra.media.MediaProperties;
import com.fitset.core.domain.exercise.MuscleCategory;
import com.fitset.core.domain.exercise.repository.EquipmentCategoryRepository;
import com.fitset.core.domain.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.repository.ExerciseRepository;
import com.fitset.core.domain.exercise.repository.MuscleCategoryRepository;
import java.util.List;
import java.util.Set;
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
        Set<UUID> muscleIds = exerciseMuscles.stream().map(ExerciseMuscle::getMuscleId).collect(toUnmodifiableSet());
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByIdIn(muscleIds);

        return AdminGetExerciseMapper.toOutput(exercise, exerciseMuscles, muscles, equipment, mediaProperties);
    }
}
