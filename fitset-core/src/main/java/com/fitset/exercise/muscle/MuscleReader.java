package com.fitset.exercise.muscle;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.common.Implement;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@Implement
@RequiredArgsConstructor
public class MuscleReader {

    private final MuscleRepository muscleRepository;

    public List<Muscle> readAll() {
        return muscleRepository.findAll();
    }

    public List<Muscle> readAllByIdsInOrder(Collection<UUID> muscleIds) {
        return muscleRepository.findAllByIdIn(muscleIds);
    }

    public Map<UUID, Muscle> readAllByIds(Collection<UUID> muscleIds) {
        Set<UUID> distinctIds = Set.copyOf(muscleIds);
        if (distinctIds.isEmpty()) {
            return Map.of();
        }
        return muscleRepository.findAllByIdIn(distinctIds).stream()
                .collect(Collectors.toMap(Muscle::getId, Function.identity()));
    }

    public void verifyAllExist(Collection<UUID> muscleIds) {
        Set<UUID> distinctIds = Set.copyOf(muscleIds);
        if (muscleRepository.countByIdIn(distinctIds) != distinctIds.size()) {
            throw new BusinessException(ErrorCode.MUSCLE_NOT_FOUND);
        }
    }
}
