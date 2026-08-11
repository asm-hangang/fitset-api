package com.fitset.exercise.repository;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.dto.ExerciseSummary;
import java.util.Collection;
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

    @Query("""
            select new com.fitset.exercise.dto.ExerciseSummary(e.id, e.slug, e.name, e.exerciseType)
            from Exercise e
            where e.id in :ids
            """)
    List<ExerciseSummary> findSummariesByIds(Collection<UUID> ids);

    long countByIdIn(Collection<UUID> ids);

    Optional<Exercise> findById(UUID id);

    Optional<Exercise> findBySlug(String slug);

    @Query("select e.id from Exercise e where e.slug = :slug")
    Optional<UUID> findIdBySlug(String slug);
}
