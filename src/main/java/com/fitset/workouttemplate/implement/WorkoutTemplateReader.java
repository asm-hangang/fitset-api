package com.fitset.workouttemplate.implement;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import com.fitset.workouttemplate.repository.WorkoutTemplateRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WorkoutTemplateReader {

    private final WorkoutTemplateRepository workoutTemplateRepository;

    public WorkoutTemplate read(UUID workoutTemplateId) {
        return workoutTemplateRepository.findById(workoutTemplateId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
    }

    public List<WorkoutTemplate> readAllOwnedBy(UUID userId) {
        return workoutTemplateRepository.findAllByUserIdOrderByUpdatedAtDesc(userId);
    }
}
