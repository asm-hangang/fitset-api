package com.fitset.exercise.repository;

import com.fitset.exercise.domain.Exercise;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface ExerciseRepository extends Repository<Exercise, UUID> {

    @Query("""
            select distinct e from Exercise e
            left join fetch e.exerciseMuscles em
            left join fetch em.muscle
            """)
    List<Exercise> findAllWithMuscles();
}
