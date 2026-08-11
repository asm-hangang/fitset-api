package com.fitset.exercise.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.dto.ExerciseDetailResponse;
import com.fitset.exercise.dto.ExerciseResponse;
import com.fitset.exercise.repository.EquipmentRepository;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.exercise.repository.MuscleRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExerciseQueryService {

    private final ExerciseRepository exerciseRepository;
    private final MuscleRepository muscleRepository;
    private final EquipmentRepository equipmentRepository;
    private final MediaUrlFactory mediaUrlFactory;

    public List<ExerciseResponse> getExercises() {
        List<Exercise> exercises = exerciseRepository.findAllWithMuscles();
        Map<UUID, Muscle> muscles = findMuscles(exercises);
        Map<UUID, Equipment> equipments = findEquipments(exercises);

        return exercises.stream()
                .map(exercise -> ExerciseResponse.from(exercise, muscles, equipments, mediaUrlFactory))
                .toList();
    }

    public ExerciseDetailResponse getExercise(UUID exerciseId) {
        Exercise exercise = exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));
        List<Exercise> one = List.of(exercise);

        return ExerciseDetailResponse.from(exercise, findMuscles(one), findEquipments(one), mediaUrlFactory);
    }

    // 종목이 참조하는 근육·장비는 FK 가 보장하므로 존재 검증 없이 값만 채운다.
    private Map<UUID, Muscle> findMuscles(Collection<Exercise> exercises) {
        Set<UUID> muscleIds = exercises.stream()
                .flatMap(exercise -> exercise.muscleIds().stream())
                .collect(Collectors.toSet());
        if (muscleIds.isEmpty()) {
            return Map.of();
        }
        return muscleRepository.findAllByIdIn(muscleIds).stream()
                .collect(Collectors.toMap(Muscle::getId, Function.identity()));
    }

    private Map<UUID, Equipment> findEquipments(Collection<Exercise> exercises) {
        Set<UUID> equipmentIds = exercises.stream().map(Exercise::getEquipmentId).collect(Collectors.toSet());
        if (equipmentIds.isEmpty()) {
            return Map.of();
        }
        return equipmentRepository.findAllByIdIn(equipmentIds).stream()
                .collect(Collectors.toMap(Equipment::getId, Function.identity()));
    }
}
