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
import com.fitset.core.exercise.repository.ExerciseRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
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
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final EquipmentCategoryRepository equipmentCategoryRepository;
    private final MediaProperties mediaProperties;

    @Transactional(readOnly = true)
    public ExerciseListResponse getExercises() {
        List<Exercise> exercises = exerciseRepository.findAll();
        List<MuscleCategory> muscles = muscleCategoryRepository.findAll();
        List<EquipmentCategory> equipments = equipmentCategoryRepository.findAll();

        return ExerciseListResponse.of(exercises, muscles, equipments, mediaProperties);
    }

    @Transactional(readOnly = true)
    public ExerciseDetailResponse getExercise(UUID exerciseId) {
        Exercise exercise = requireExercise(exerciseId);
        EquipmentCategory equipment = requireEquipmentCategory(exercise.getEquipmentId());

        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByIdIn(exercise.muscleIds());

        return ExerciseDetailResponse.of(exercise, muscles, equipment, mediaProperties);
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
    public List<Exercise> getExercisesByIds(Collection<UUID> exerciseIds) {
        return exerciseRepository.findAllByIdIn(exerciseIds);
    }

    @Transactional(readOnly = true)
    public List<Exercise> getExercisesWithMusclesByIds(Collection<UUID> exerciseIds) {
        return exerciseRepository.findWithMusclesByIdIn(exerciseIds);
    }

    @Transactional(readOnly = true)
    public ExerciseMuscles getExerciseMusclesByExerciseIds(Collection<UUID> exerciseIds) {
        return ExerciseMuscles.from(exerciseRepository.findAllByIdIn(exerciseIds));
    }

    @Transactional(readOnly = true)
    public List<MuscleCategory> getMusclesByExerciseIds(Collection<UUID> exerciseIds) {
        return muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);
    }

    private Exercise requireExercise(UUID id) {
        return exerciseRepository
                .findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND));
    }

    private EquipmentCategory requireEquipmentCategory(UUID id) {
        return equipmentCategoryRepository
                .findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.EQUIPMENT_NOT_FOUND));
    }
}
