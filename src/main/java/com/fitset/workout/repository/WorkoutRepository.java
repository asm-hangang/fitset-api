package com.fitset.workout.repository;

import com.fitset.workout.domain.Workout;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface WorkoutRepository extends Repository<Workout, UUID> {

    Optional<Workout> findById(UUID id);

    long countByUserId(UUID userId);

    Workout save(Workout workout);

    void delete(Workout workout);

    void deleteAllByUserId(UUID userId);
}
