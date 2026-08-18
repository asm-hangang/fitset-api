package com.fitset.exercise.implement;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.repository.MuscleRepository;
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
public class MuscleReader {

    private final MuscleRepository muscleRepository;

    public List<Muscle> readAll() {
        return muscleRepository.findAll();
    }

    public List<Muscle> readAllByIdsInOrder(Collection<UUID> muscleIds) {
        return findAllExisting(Set.copyOf(muscleIds));
    }

    public Map<UUID, Muscle> readAllByIds(Collection<UUID> muscleIds) {
        Set<UUID> distinctIds = Set.copyOf(muscleIds);
        if (distinctIds.isEmpty()) {
            return Map.of();
        }

        return findAllExisting(distinctIds).stream()
                .collect(Collectors.toMap(Muscle::getId, Function.identity()));
    }

    private List<Muscle> findAllExisting(Set<UUID> distinctIds) {
        List<Muscle> muscles = muscleRepository.findAllByIdIn(distinctIds);
        if (muscles.size() != distinctIds.size()) {
            throw new BusinessException(ErrorCode.MUSCLE_NOT_FOUND);
        }
        return muscles;
    }
}
