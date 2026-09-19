package com.fitset.workout.repository;

import com.fitset.workout.domain.ExerciseSetHistory;
import com.fitset.workout.entity.WorkoutExerciseSetEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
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
            select new com.fitset.workout.domain.ExerciseSetHistory(
                       s.id, s.createdAt, s.orderIndex, s.weight, s.reps, s.duration, s.rest)
            from WorkoutExerciseSetEntity s
            where s.userId = :userId and s.exerciseId = :exerciseId
            order by s.createdAt desc, s.id desc
            """)
    Slice<ExerciseSetHistory> findPageByUserIdAndExerciseId(
            @Param("userId") UUID userId,
            @Param("exerciseId") UUID exerciseId,
            Pageable pageable);

    @Query("""
            select s from WorkoutExerciseSetEntity s
            where s.userId = :userId and s.exerciseId = :exerciseId and s.oneRepMax > 0
            order by s.oneRepMax desc, s.createdAt asc
            limit 1
            """)
    Optional<WorkoutExerciseSetEntity> findHeaviestByUserIdAndExerciseId(
            @Param("userId") UUID userId,
            @Param("exerciseId") UUID exerciseId);

    @Query("""
            select s from WorkoutExerciseSetEntity s
            where s.userId = :userId and s.exerciseId = :exerciseId and s.reps > 0
            order by s.reps desc, s.createdAt asc
            limit 1
            """)
    Optional<WorkoutExerciseSetEntity> findMostRepeatedByUserIdAndExerciseId(
            @Param("userId") UUID userId,
            @Param("exerciseId") UUID exerciseId);

    @Query("""
            select s from WorkoutExerciseSetEntity s
            where s.userId = :userId and s.exerciseId = :exerciseId and s.duration > 0
            order by s.duration desc, s.createdAt asc
            limit 1
            """)
    Optional<WorkoutExerciseSetEntity> findLongestByUserIdAndExerciseId(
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
