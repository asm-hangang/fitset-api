package com.fitset.workout.implement;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.repository.WorkoutRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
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
