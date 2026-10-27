package com.fitset.core.domain.exercise.repository;

import com.fitset.core.domain.exercise.ExerciseMuscle;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface ExerciseMuscleRepository extends Repository<ExerciseMuscle, UUID> {

    List<ExerciseMuscle> findByExerciseIdIn(Collection<UUID> exerciseIds);

    List<ExerciseMuscle> saveAll(Iterable<ExerciseMuscle> exerciseMuscles);

    @Modifying
    @Query("delete from ExerciseMuscle em where em.exerciseId = :exerciseId")
    void deleteAllByExerciseId(@Param("exerciseId") UUID exerciseId);
}
