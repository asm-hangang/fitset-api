package com.fitset.core.domain.exercise;

import java.util.Collection;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExerciseMuscleRepository extends JpaRepository<ExerciseMuscle, UUID> {

    ExerciseMuscles findByExerciseIdIn(Collection<UUID> exerciseIds);

    @Modifying
    @Query("delete from ExerciseMuscle em where em.exerciseId = :exerciseId")
    void deleteAllByExerciseId(@Param("exerciseId") UUID exerciseId);
}
