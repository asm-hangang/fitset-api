package com.fitset.exercise.repository;

import com.fitset.exercise.domain.Exercise;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface ExerciseRepository extends Repository<Exercise, UUID> {

    /**
     * 전체 종목을 주요/보조 근육과 함께 전건 조회한다(N+1 회피).
     */
    @Query("""
            select distinct e from Exercise e
            left join fetch e.exerciseMuscles em
            left join fetch em.muscle
            """)
    List<Exercise> findAllWithMuscles();
}
