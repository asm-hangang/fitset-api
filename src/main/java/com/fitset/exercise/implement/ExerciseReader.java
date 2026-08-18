package com.fitset.exercise.implement;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.repository.ExerciseRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ExerciseReader {

    private final ExerciseRepository exerciseRepository;

    public Exercise read(UUID exerciseId) {
        return exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));
    }

    public List<Exercise> readAllWithMuscles() {
        return exerciseRepository.findAllWithMuscles();
    }

    public Map<UUID, Exercise> readAllByIds(Collection<UUID> exerciseIds) {
        Set<UUID> distinctIds = Set.copyOf(exerciseIds);
        if (distinctIds.isEmpty()) {
            return Map.of();
        }

        Map<UUID, Exercise> exercises = exerciseRepository.findAllByIdIn(distinctIds).stream()
                .collect(Collectors.toMap(Exercise::getId, Function.identity()));
        if (exercises.size() != distinctIds.size()) {
            throw new BusinessException(ErrorCode.EXERCISE_NOT_FOUND);
        }
        return exercises;
    }
}
