package com.fitset.workout.repository;

import com.fitset.workout.domain.PersonalRecordCandidate;
import com.fitset.workout.entity.WorkoutExerciseSetEntity;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface WorkoutExerciseSetRepository extends Repository<WorkoutExerciseSetEntity, UUID> {

    WorkoutExerciseSetEntity save(WorkoutExerciseSetEntity workoutExerciseSet);

    void flush();

    @Query("""
            select s from WorkoutExerciseSetEntity s
            where s.workoutExerciseId in (
                      select e.id from WorkoutExerciseEntity e where e.workoutId in :workoutIds)
            order by s.orderIndex asc
            """)
    List<WorkoutExerciseSetEntity> findByWorkoutIds(
            @Param("workoutIds") Collection<UUID> workoutIds);

    // 최고 기록을 처음부터 다시 세울 때 쓴다. 엔티티 사이에 연관이 없어 식별자로 맞붙인다.
    @Query("""
            select new com.fitset.workout.domain.PersonalRecordCandidate(
                       s.id, e.exerciseId, e.workoutId, w.startedAt, s.weight, s.reps, s.duration)
            from WorkoutExerciseSetEntity s, WorkoutExerciseEntity e, WorkoutEntity w
            where s.workoutExerciseId = e.id
              and e.workoutId = w.id
              and w.userId = :userId
              and e.exerciseId in :exerciseIds
            """)
    List<PersonalRecordCandidate> findCandidatesByUserIdAndExerciseIds(
            @Param("userId") UUID userId,
            @Param("exerciseIds") Collection<UUID> exerciseIds);

    // 최고 기록이 가리키는 세트의 실제 값을 읽는다.
    @Query("""
            select new com.fitset.workout.domain.PersonalRecordCandidate(
                       s.id, e.exerciseId, e.workoutId, w.startedAt, s.weight, s.reps, s.duration)
            from WorkoutExerciseSetEntity s, WorkoutExerciseEntity e, WorkoutEntity w
            where s.workoutExerciseId = e.id
              and e.workoutId = w.id
              and s.id in :setIds
            """)
    List<PersonalRecordCandidate> findCandidatesByIds(@Param("setIds") Collection<UUID> setIds);

    @Modifying
    @Query("""
            delete from WorkoutExerciseSetEntity s
            where s.workoutExerciseId in (
                      select e.id from WorkoutExerciseEntity e where e.workoutId = :workoutId)
            """)
    void deleteByWorkoutId(@Param("workoutId") UUID workoutId);
}
