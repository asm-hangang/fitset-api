package com.fitset.exercise.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.component.MediaUrlFactory;
import com.fitset.exercise.dto.ExerciseDetailResponse;
import com.fitset.exercise.dto.ExerciseResponse;
import com.fitset.exercise.entity.EquipmentEntity;
import com.fitset.exercise.entity.ExerciseEntity;
import com.fitset.exercise.entity.ExerciseMuscleEntity;
import com.fitset.exercise.entity.MuscleEntity;
import com.fitset.exercise.repository.EquipmentRepository;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.exercise.repository.MuscleRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExerciseService {

    private final ExerciseRepository exerciseRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleRepository muscleRepository;
    private final EquipmentRepository equipmentRepository;
    private final MediaUrlFactory mediaUrlFactory;

    public List<ExerciseResponse> getExercises() {
        List<ExerciseEntity> exercises = exerciseRepository.findAll();
        List<ExerciseMuscleEntity> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(
                exercises.stream().map(ExerciseEntity::getId).toList());
        List<MuscleEntity> muscles = muscleRepository.findAllByIdIn(muscleIdsOf(exerciseMuscles));
        List<EquipmentEntity> equipments = equipmentRepository.findAllByIdIn(
                exercises.stream().map(ExerciseEntity::getEquipmentId).collect(toUnmodifiableSet()));

        return ExerciseResponse.ofAll(exercises, exerciseMuscles, muscles, equipments, mediaUrlFactory);
    }

    public ExerciseDetailResponse getExercise(UUID exerciseId) {
        ExerciseEntity exercise = exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));
        List<ExerciseMuscleEntity> exerciseMuscles =
                exerciseMuscleRepository.findByExerciseIdIn(List.of(exerciseId));
        List<MuscleEntity> muscles = muscleRepository.findAllByIdIn(muscleIdsOf(exerciseMuscles));
        EquipmentEntity equipment = equipmentRepository.findById(exercise.getEquipmentId())
                .orElseThrow(() -> new BusinessException(ErrorCode.EQUIPMENT_NOT_FOUND));

        return ExerciseDetailResponse.of(exercise, exerciseMuscles, muscles, equipment, mediaUrlFactory);
    }

    private Set<UUID> muscleIdsOf(List<ExerciseMuscleEntity> exerciseMuscles) {
        return exerciseMuscles.stream()
                .map(ExerciseMuscleEntity::getMuscleId)
                .collect(toUnmodifiableSet());
    }
}
