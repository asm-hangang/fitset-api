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
            select s from WorkoutExerciseSetEntity s, WorkoutExerciseEntity e, WorkoutEntity w
            where s.workoutExerciseId = e.id and e.workoutId = w.id
              and w.userId = :userId and e.exerciseId = :exerciseId
              and s.weight > 0 and s.reps > 0
            order by case when s.reps <= 1 then s.weight else s.weight * (30 + s.reps) / 30 end desc, s.id asc
            limit 1
            """)
    Optional<WorkoutExerciseSetEntity> findBestByEstimatedOneRepMax(
            @Param("userId") UUID userId,
            @Param("exerciseId") UUID exerciseId);

    @Query("""
            select s from WorkoutExerciseSetEntity s, WorkoutExerciseEntity e, WorkoutEntity w
            where s.workoutExerciseId = e.id and e.workoutId = w.id
              and w.userId = :userId and e.exerciseId = :exerciseId
              and s.reps > 0
            order by s.reps desc, s.id asc
            limit 1
            """)
    Optional<WorkoutExerciseSetEntity> findBestByReps(
            @Param("userId") UUID userId,
            @Param("exerciseId") UUID exerciseId);

    @Query("""
            select s from WorkoutExerciseSetEntity s, WorkoutExerciseEntity e, WorkoutEntity w
            where s.workoutExerciseId = e.id and e.workoutId = w.id
              and w.userId = :userId and e.exerciseId = :exerciseId
              and s.duration > 0
            order by s.duration desc, s.id asc
            limit 1
            """)
    Optional<WorkoutExerciseSetEntity> findBestByDuration(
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
