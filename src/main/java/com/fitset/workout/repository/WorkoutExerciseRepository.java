package com.fitset.workout.repository;

import com.fitset.workout.entity.WorkoutExerciseEntity;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface WorkoutExerciseRepository extends Repository<WorkoutExerciseEntity, UUID> {

    WorkoutExerciseEntity save(WorkoutExerciseEntity workoutExercise);

    List<WorkoutExerciseEntity> findByWorkoutIdInOrderByOrderIndexAsc(Collection<UUID> workoutIds);

    List<WorkoutExerciseEntity> findByWorkoutIdInAndExerciseIdIn(
            Collection<UUID> workoutIds, Collection<UUID> exerciseIds);

    @Modifying
    @Query("delete from WorkoutExerciseEntity e where e.workoutId = :workoutId")
    void deleteByWorkoutId(@Param("workoutId") UUID workoutId);
}
