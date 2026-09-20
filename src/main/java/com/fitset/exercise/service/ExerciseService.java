package com.fitset.exercise.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.component.MediaUrlFactory;
import com.fitset.exercise.dto.ExerciseDetailResponse;
import com.fitset.exercise.dto.ExerciseResponse;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.Muscle;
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
        List<Exercise> exercises = exerciseRepository.findAll();
        List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(
                exercises.stream().map(Exercise::getId).toList());
        List<Muscle> muscles = muscleRepository.findAllByIdIn(muscleIdsOf(exerciseMuscles));
        List<Equipment> equipments = equipmentRepository.findAllByIdIn(
                exercises.stream().map(Exercise::getEquipmentId).collect(toUnmodifiableSet()));

        return ExerciseResponse.ofAll(exercises, exerciseMuscles, muscles, equipments, mediaUrlFactory);
    }

    public ExerciseDetailResponse getExercise(UUID exerciseId) {
        Exercise exercise = exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));
        List<ExerciseMuscle> exerciseMuscles =
                exerciseMuscleRepository.findByExerciseIdIn(List.of(exerciseId));
        List<Muscle> muscles = muscleRepository.findAllByIdIn(muscleIdsOf(exerciseMuscles));
        Equipment equipment = equipmentRepository.findById(exercise.getEquipmentId())
                .orElseThrow(() -> new BusinessException(ErrorCode.EQUIPMENT_NOT_FOUND));

        return ExerciseDetailResponse.of(exercise, exerciseMuscles, muscles, equipment, mediaUrlFactory);
    }

    private Set<UUID> muscleIdsOf(List<ExerciseMuscle> exerciseMuscles) {
        return exerciseMuscles.stream()
                .map(ExerciseMuscle::getMuscleId)
                .collect(toUnmodifiableSet());
    }
}
