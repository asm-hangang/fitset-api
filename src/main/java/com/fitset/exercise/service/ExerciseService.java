package com.fitset.exercise.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.exercise.domain.MediaProperties;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.dto.EquipmentResponse;
import com.fitset.exercise.dto.ExerciseDetailResponse;
import com.fitset.exercise.dto.ExerciseResponse;
import com.fitset.exercise.dto.MuscleResponse;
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
    private final MediaProperties mediaProperties;

    public List<ExerciseResponse> getExercises() {
        List<Exercise> exercises = exerciseRepository.findAll();
        List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(
                exercises.stream().map(Exercise::getId).toList());

        return ExerciseResponse.ofAll(exercises, exerciseMuscles,
                muscleRepository.findAll(), equipmentRepository.findAll(), mediaProperties);
    }

    public void verifyExercisesExist(Set<UUID> exerciseIds) {
        if (exerciseRepository.countByIdIn(exerciseIds) != exerciseIds.size()) {
            throw new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND);
        }
    }

    public ExerciseDetailResponse getExercise(UUID exerciseId) {
        Exercise exercise = exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND));
        Equipment equipment = equipmentRepository.findById(exercise.getEquipmentId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.EQUIPMENT_NOT_FOUND));
        List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(List.of(exerciseId));
        List<Muscle> muscles = muscleRepository.findAllByIdIn(
                exerciseMuscles.stream().map(ExerciseMuscle::getMuscleId).collect(toUnmodifiableSet()));

        return ExerciseDetailResponse.of(exercise, exerciseMuscles, muscles, equipment, mediaProperties);
    }

    public List<MuscleResponse> getMuscles() {
        return MuscleResponse.ofAll(muscleRepository.findAll(), mediaProperties);
    }

    public List<EquipmentResponse> getEquipments() {
        return EquipmentResponse.ofAll(equipmentRepository.findAll(), mediaProperties);
    }
}
