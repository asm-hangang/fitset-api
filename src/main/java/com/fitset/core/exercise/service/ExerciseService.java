package com.fitset.core.exercise.service;

import com.fitset.core.exercise.domain.EquipmentCategory;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.dto.EquipmentListResponse;
import com.fitset.core.exercise.dto.ExerciseDetailResponse;
import com.fitset.core.exercise.dto.ExerciseListResponse;
import com.fitset.core.exercise.dto.MuscleListResponse;
import com.fitset.core.exercise.repository.EquipmentCategoryRepository;
import com.fitset.core.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.exercise.repository.ExerciseRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.global.infra.media.MediaProperties;
import java.util.Collection;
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
        List<UUID> exerciseIds = exercises.stream().map(Exercise::getId).toList();
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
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

    @Transactional(readOnly = true)
    public List<MuscleCategory> getMusclesByIds(Collection<UUID> muscleIds) {
        return muscleCategoryRepository.findAllByIdIn(muscleIds);
    }

    @Transactional(readOnly = true)
    public void verifyAllMusclesExist(Collection<UUID> muscleIds) {
        muscleCategoryRepository.verifyAllExistByIdIn(muscleIds);
    }

    @Transactional(readOnly = true)
    public List<Exercise> getExercisesByIds(Collection<UUID> exerciseIds) {
        return exerciseRepository.findAllByIdIn(exerciseIds);
    }

    @Transactional(readOnly = true)
    public List<Exercise> getRequiredExercisesByIds(Collection<UUID> exerciseIds) {
        return exerciseRepository.getAllByIdIn(exerciseIds);
    }

    @Transactional(readOnly = true)
    public void verifyAllExercisesExist(Collection<UUID> exerciseIds) {
        exerciseRepository.verifyAllExistByIdIn(exerciseIds);
    }

    @Transactional(readOnly = true)
    public List<MuscleCategory> getAllMuscles() {
        return muscleCategoryRepository.findAll();
    }

    @Transactional(readOnly = true)
    public ExerciseMuscles getExerciseMusclesByExerciseIds(Collection<UUID> exerciseIds) {
        return exerciseMuscleRepository.findByExerciseIdIn(exerciseIds);
    }

    @Transactional(readOnly = true)
    public List<MuscleCategory> getMusclesByExerciseIds(Collection<UUID> exerciseIds) {
        return muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);
    }
}
