package com.fitset.exercise.repository;

import com.fitset.exercise.domain.Muscle;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface MuscleRepository extends Repository<Muscle, UUID> {

    List<Muscle> findAll();

    List<Muscle> findAllByIdIn(Collection<UUID> ids);

    @Query("""
            select m from Muscle m
            where m.id in (select em.muscleId from ExerciseMuscle em where em.exerciseId in :exerciseIds)""")
    List<Muscle> findAllByExerciseIdIn(@Param("exerciseIds") Collection<UUID> exerciseIds);

    long countByIdIn(Collection<UUID> ids);
}
