package com.fitset.domain.training.workout.repository;

import com.fitset.domain.training.workout.domain.WorkoutHeartRate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkoutHeartRateRepository extends JpaRepository<WorkoutHeartRate, UUID> {

    Optional<WorkoutHeartRate> findByWorkoutId(UUID workoutId);

    void deleteByWorkoutId(UUID workoutId);

    void deleteAllByUserId(UUID userId);
}
