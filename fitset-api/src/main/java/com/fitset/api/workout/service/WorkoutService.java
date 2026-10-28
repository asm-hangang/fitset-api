package com.fitset.api.workout.service;

import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.repository.WorkoutRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WorkoutService {

    private final WorkoutRepository workoutRepository;

    public Workout getWorkout(UUID loginUserId, UUID workoutId) {
        Workout found = workoutRepository.getByIdAndDeletedAtIsNull(workoutId);
        found.verifyOwner(loginUserId);

        return found;
    }
}
