package com.fitset.workouthistory;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.workouthistory.domain.WorkoutHistory;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WorkoutHistoryReader {

    private final WorkoutHistoryRepository workoutHistoryRepository;

    public WorkoutHistory read(UUID workoutHistoryId) {
        return workoutHistoryRepository.findById(workoutHistoryId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKOUT_NOT_FOUND));
    }
}
