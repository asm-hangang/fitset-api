package com.fitset.admin.exercise.usecase;

import com.fitset.admin.exercise.usecase.mapper.AdminGetExercisesMapper;
import com.fitset.core.domain.exercise.Difficulty;
import com.fitset.core.domain.exercise.EquipmentCategory;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.exercise.MuscleCategory;
import com.fitset.core.infra.media.MediaProperties;
import com.fitset.core.domain.exercise.repository.EquipmentCategoryRepository;
import com.fitset.core.domain.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.repository.ExerciseRepository;
import com.fitset.core.domain.exercise.repository.MuscleCategoryRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminGetExercisesUseCase {

    private final ExerciseRepository exerciseRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final EquipmentCategoryRepository equipmentCategoryRepository;
    private final MediaProperties mediaProperties;

    public record Output(
            List<Exercise> items
    ) {

        public record Exercise(
                UUID id,
                String name,
                Difficulty difficulty,
                ExerciseType exerciseType,
                List<Muscle> primaryMuscles,
                List<Muscle> secondaryMuscles,
                Equipment equipment,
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
        }
    }

    public Output execute() {
        List<Exercise> exercises = exerciseRepository.findAll();
        List<UUID> exerciseIds = exercises.stream().map(Exercise::getId).toList();
        List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
        List<MuscleCategory> muscles = muscleCategoryRepository.findAll();
        List<EquipmentCategory> equipments = equipmentCategoryRepository.findAll();

        return AdminGetExercisesMapper.toOutput(exercises, exerciseMuscles, muscles, equipments, mediaProperties);
    }
}
