package com.fitset.workout.repository;

import com.fitset.common.DataAccess;
import com.fitset.workout.domain.Workout;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

@DataAccess
public interface WorkoutRepository extends Repository<Workout, UUID> {

    List<Workout> findAllByUserIdOrderByStartedAtDesc(UUID userId);

    Optional<Workout> findById(UUID id);

    Workout save(Workout workout);

    void delete(Workout workout);

    void flush();
}
