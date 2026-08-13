package com.fitset.workout;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.common.Implement;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@Implement
@RequiredArgsConstructor
public class WorkoutReader {

    private final WorkoutRepository workoutRepository;

    public Workout read(UUID workoutId) {
        return workoutRepository.findById(workoutId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKOUT_NOT_FOUND));
    }

    public List<Workout> readAllOwnedBy(UUID userId) {
        return workoutRepository.findAllByUserIdOrderByStartedAtDesc(userId);
    }
}
