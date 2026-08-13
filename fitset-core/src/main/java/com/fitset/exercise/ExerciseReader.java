package com.fitset.exercise;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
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

    // 이미 저장된 참조는 FK 가 보장하므로 존재 검증 없이 값만 채운다.
    public Map<UUID, Exercise> readAllByIds(Collection<UUID> exerciseIds) {
        Set<UUID> distinctIds = Set.copyOf(exerciseIds);
        if (distinctIds.isEmpty()) {
            return Map.of();
        }
        return exerciseRepository.findAllByIdIn(distinctIds).stream()
                .collect(Collectors.toMap(Exercise::getId, Function.identity()));
    }

    public void verifyAllExist(Collection<UUID> exerciseIds) {
        Set<UUID> distinctIds = Set.copyOf(exerciseIds);
        if (exerciseRepository.countByIdIn(distinctIds) != distinctIds.size()) {
            throw new BusinessException(ErrorCode.EXERCISE_NOT_FOUND);
        }
    }
}
