package com.fitset.workout.repository;

import com.fitset.workout.domain.Workout;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface WorkoutRepository extends Repository<Workout, UUID> {

    Optional<Workout> findById(UUID id);

    @Query("select w.startedAt from Workout w where w.userId = :userId")
    List<Instant> findStartedAtByUserId(UUID userId);

    Workout save(Workout workout);

    void delete(Workout workout);

    void deleteAllByUserId(UUID userId);
}
