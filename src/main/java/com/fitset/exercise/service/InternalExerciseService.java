package com.fitset.exercise.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.dto.InternalExerciseResponse;
import com.fitset.exercise.repository.EquipmentRepository;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.exercise.repository.MuscleRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InternalExerciseService {

    private final ExerciseRepository exerciseRepository;
    private final MuscleRepository muscleRepository;
    private final EquipmentRepository equipmentRepository;
    private final MediaUrlFactory mediaUrlFactory;

    public InternalExerciseResponse getExercise(String slug) {
        Exercise exercise = exerciseRepository.findBySlug(slug)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));

        return InternalExerciseResponse.from(exercise, findMuscles(exercise), findEquipment(exercise), mediaUrlFactory);
    }

    private Map<UUID, Muscle> findMuscles(Exercise exercise) {
        List<UUID> muscleIds = exercise.muscleIds();
        if (muscleIds.isEmpty()) {
            return Map.of();
        }
        return muscleRepository.findAllByIdIn(muscleIds).stream()
                .collect(Collectors.toMap(Muscle::getId, Function.identity()));
    }

    private Equipment findEquipment(Exercise exercise) {
        return equipmentRepository.findById(exercise.getEquipmentId())
                .orElseThrow(() -> new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));
    }
}
