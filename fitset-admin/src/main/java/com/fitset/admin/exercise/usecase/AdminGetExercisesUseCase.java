package com.fitset.admin.exercise.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toMap;

import com.fitset.admin.exercise.usecase.output.ExerciseOutput;
import com.fitset.core.domain.exercise.EquipmentCategory;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.MediaProperties;
import com.fitset.core.domain.exercise.MuscleCategory;
import com.fitset.core.domain.exercise.repository.EquipmentCategoryRepository;
import com.fitset.core.domain.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.repository.ExerciseRepository;
import com.fitset.core.domain.exercise.repository.MuscleCategoryRepository;
import java.util.List;
import java.util.Map;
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
            List<ExerciseOutput> items
    ) {

        static Output of(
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
                    .map(exercise -> ExerciseOutput.of(
                            exercise,
                            musclesByExerciseId.getOrDefault(exercise.getId(), List.of()),
                            muscleById,
                            equipmentById.get(exercise.getEquipmentId()),
                            mediaProperties))
                    .toList());
        }
    }

    public Output execute() {
        List<Exercise> exercises = exerciseRepository.findAll();

        return Output.of(
                exercises,
                exerciseMuscleRepository.findByExerciseIdIn(exercises.stream().map(Exercise::getId).toList()),
                muscleCategoryRepository.findAll(),
                equipmentCategoryRepository.findAll(),
                mediaProperties);
    }
}
