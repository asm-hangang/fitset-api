package com.fitset.exercise.component;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.repository.ExerciseRepository;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ExerciseValidator {

    private final ExerciseRepository exerciseRepository;

    public void verifyAllExist(Set<UUID> exerciseIds) {
        if (exerciseRepository.countByIdIn(exerciseIds) != exerciseIds.size()) {
            throw new BusinessException(ErrorCode.EXERCISE_NOT_FOUND);
        }
    }
}
