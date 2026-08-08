package com.fitset.exercise.repository;

import com.fitset.exercise.domain.Exercise;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface ExerciseRepository extends Repository<Exercise, UUID> {

    @Query("""
            select e
            from Exercise e
              left join fetch e.exerciseMuscles em
              left join fetch em.muscle
              join fetch e.equipment
            """)
    List<Exercise> findAllWithMusclesAndEquipment();

    Optional<Exercise> findById(UUID id);

    Optional<Exercise> findBySlug(String slug);
}
