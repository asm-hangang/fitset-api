package com.fitset.exercise.repository;

import com.fitset.common.DataAccess;
import com.fitset.exercise.domain.Exercise;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

@DataAccess
public interface ExerciseRepository extends Repository<Exercise, UUID> {

    @Query("""
            select distinct e
            from Exercise e
              left join fetch e.exerciseMuscles
            """)
    List<Exercise> findAllWithMuscles();

    List<Exercise> findAllByIdIn(Collection<UUID> ids);

    Optional<Exercise> findById(UUID id);
}
