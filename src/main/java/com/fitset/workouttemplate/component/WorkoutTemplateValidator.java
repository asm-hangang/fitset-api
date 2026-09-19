package com.fitset.workouttemplate.component;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.workouttemplate.repository.WorkoutTemplateRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WorkoutTemplateValidator {

    private final WorkoutTemplateRepository workoutTemplateRepository;

    public void verifyExistsIfPresent(UUID workoutTemplateId) {
        if (workoutTemplateId != null && !workoutTemplateRepository.existsById(workoutTemplateId)) {
            throw new BusinessException(ErrorCode.ROUTINE_NOT_FOUND);
        }
    }
}
