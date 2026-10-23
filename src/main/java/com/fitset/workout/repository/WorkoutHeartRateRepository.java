package com.fitset.workout.repository;

import com.fitset.workout.domain.WorkoutHeartRate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface WorkoutHeartRateRepository extends Repository<WorkoutHeartRate, UUID> {

    Optional<WorkoutHeartRate> findByWorkoutId(UUID workoutId);

    WorkoutHeartRate save(WorkoutHeartRate heartRate);

    void deleteByWorkoutId(UUID workoutId);

    void deleteAllByUserId(UUID userId);
}
