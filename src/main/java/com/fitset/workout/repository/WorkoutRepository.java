package com.fitset.workout.repository;

import com.fitset.workout.domain.Workout;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.repository.Repository;

public interface WorkoutRepository extends Repository<Workout, UUID> {

    Optional<Workout> findByIdAndDeletedAtIsNull(UUID id);

    Optional<Workout> findByUserIdAndClientId(UUID userId, UUID clientId);

    long countByUserIdAndDeletedAtIsNull(UUID userId);

    long countByDeletedAtIsNull();

    @Query("select w.startedAt from Workout w where w.userId = :userId and w.deletedAt is null")
    List<Instant> findStartedAtByUserId(UUID userId);

    Workout save(Workout workout);

    @Modifying
    @Query("update Workout w set w.workoutTemplateId = null where w.workoutTemplateId = :workoutTemplateId")
    void clearWorkoutTemplateId(@Param("workoutTemplateId") UUID workoutTemplateId);

    void deleteAllByUserId(UUID userId);
}
