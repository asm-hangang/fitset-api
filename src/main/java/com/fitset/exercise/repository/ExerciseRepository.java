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

    /** 다른 도메인이 참조하는 값만 뽑는다. 엔티티로 읽으면 쓰지 않는 instructions(JSON) 까지 실려 온다. */
    @Query("""
            select new com.fitset.exercise.dto.ExerciseSummary(e.id, e.slug, e.name, e.exerciseType)
            from Exercise e
            where e.id in :ids
            """)
    List<ExerciseSummary> findSummariesByIds(Collection<UUID> ids);

    Optional<Exercise> findById(UUID id);

    Optional<Exercise> findBySlug(String slug);
}
