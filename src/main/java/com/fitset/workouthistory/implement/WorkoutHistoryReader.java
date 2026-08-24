package com.fitset.workouthistory.implement;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.workouthistory.domain.WorkoutHistory;
import com.fitset.workouthistory.repository.WorkoutHistoryRepository;
import java.util.List;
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

    public List<WorkoutHistory> readAllOwnedBy(UUID userId) {
        return workoutHistoryRepository.findAllByUserIdOrderByStartedAtDesc(userId);
    }
}
