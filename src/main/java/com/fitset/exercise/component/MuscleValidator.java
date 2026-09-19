package com.fitset.exercise.component;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.repository.MuscleRepository;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MuscleValidator {

    private final MuscleRepository muscleRepository;

    public void verifyAllExist(Collection<UUID> muscleIds) {
        Set<UUID> distinctIds = Set.copyOf(muscleIds);
        if (muscleRepository.countByIdIn(distinctIds) != distinctIds.size()) {
            throw new BusinessException(ErrorCode.MUSCLE_NOT_FOUND);
        }
    }
}
