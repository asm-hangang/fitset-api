package com.fitset.core.exercise.repository;

import com.fitset.core.exercise.domain.Exercise;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExerciseRepository extends JpaRepository<Exercise, UUID> {

    List<Exercise> findAllByIdIn(Collection<UUID> ids);

    @EntityGraph(attributePaths = "muscles")
    List<Exercise> findWithMusclesByIdIn(Collection<UUID> ids);

    long countByIdIn(Collection<UUID> ids);
}
