package com.fitset.workout;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.workout.domain.Workout;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WorkoutReader {

    private final WorkoutFinder workoutFinder;

    public Workout read(UUID workoutId) {
        return workoutFinder.find(workoutId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKOUT_NOT_FOUND));
    }
}
