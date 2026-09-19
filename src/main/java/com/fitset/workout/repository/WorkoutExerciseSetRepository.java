package com.fitset.workout.repository;

import com.fitset.workout.entity.WorkoutExerciseSetEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface WorkoutExerciseSetRepository extends Repository<WorkoutExerciseSetEntity, UUID> {

    WorkoutExerciseSetEntity save(WorkoutExerciseSetEntity workoutExerciseSet);

    @Query("""
            select s from WorkoutExerciseSetEntity s
            where s.workoutExerciseId in (
                      select e.id from WorkoutExerciseEntity e where e.workoutId in :workoutIds)
            order by s.orderIndex asc
            """)
    List<WorkoutExerciseSetEntity> findByWorkoutIds(
            @Param("workoutIds") Collection<UUID> workoutIds);

    @Query("""
            select s from WorkoutExerciseSetEntity s
            where s.userId = :userId and s.exerciseId = :exerciseId and s.score > 0
            order by s.score desc, s.id asc
            limit 1
            """)
    Optional<WorkoutExerciseSetEntity> findBestByUserIdAndExerciseId(
            @Param("userId") UUID userId,
            @Param("exerciseId") UUID exerciseId);

    @Modifying
    @Query("""
            delete from WorkoutExerciseSetEntity s
            where s.workoutExerciseId in (
                      select e.id from WorkoutExerciseEntity e where e.workoutId = :workoutId)
            """)
    void deleteByWorkoutId(@Param("workoutId") UUID workoutId);
}
