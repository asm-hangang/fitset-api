package com.fitset.api.exercise;

import com.fitset.api.exercise.dto.EquipmentListResponse;
import com.fitset.api.exercise.dto.ExerciseDetailResponse;
import com.fitset.api.exercise.dto.ExerciseListResponse;
import com.fitset.api.exercise.dto.MuscleListResponse;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.exercise.equipment.EquipmentCategory;
import com.fitset.core.domain.exercise.equipment.EquipmentCategoryRepository;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.infra.media.MediaProperties;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ExerciseService {

    private final ExerciseRepository exerciseRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final EquipmentCategoryRepository equipmentCategoryRepository;
    private final MediaProperties mediaProperties;

    @Transactional(readOnly = true)
    public ExerciseListResponse getExercises() {
        List<Exercise> exercises = exerciseRepository.findAll();
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIdsOf(exercises));
        List<MuscleCategory> muscles = muscleCategoryRepository.findAll();
        List<EquipmentCategory> equipments = equipmentCategoryRepository.findAll();

        return ExerciseListResponse.of(exercises, exerciseMuscles, muscles, equipments, mediaProperties);
    }

    @Transactional(readOnly = true)
    public ExerciseDetailResponse getExercise(UUID exerciseId) {
        Exercise exercise = exerciseRepository.getById(exerciseId);
        EquipmentCategory equipment = equipmentCategoryRepository.getById(exercise.getEquipmentId());

        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(List.of(exerciseId));
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByIdIn(exerciseMuscles.muscleIds());

        return ExerciseDetailResponse.of(exercise, exerciseMuscles, muscles, equipment, mediaProperties);
    }

    @Transactional(readOnly = true)
    public MuscleListResponse getMuscles() {
        List<MuscleCategory> muscles = muscleCategoryRepository.findAll();

        return MuscleListResponse.of(muscles, mediaProperties);
    }

    @Transactional(readOnly = true)
    public EquipmentListResponse getEquipments() {
        List<EquipmentCategory> equipments = equipmentCategoryRepository.findAll();

        return EquipmentListResponse.of(equipments, mediaProperties);
    }

    private List<UUID> exerciseIdsOf(List<Exercise> exercises) {
        return exercises.stream().map(Exercise::getId).toList();
    }
}
