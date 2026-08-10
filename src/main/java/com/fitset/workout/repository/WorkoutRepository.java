package com.fitset.workout.repository;

import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutSet;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface WorkoutRepository extends Repository<Workout, UUID> {

    List<Workout> findAllByUserIdOrderByStartedAtDesc(UUID userId);

    List<Workout> findAllByUserIdAndStartedAtGreaterThanEqualOrderByStartedAtDesc(UUID userId, Instant since);

    List<Workout> findAllByUserIdAndStartedAtGreaterThanEqualAndStartedAtLessThanOrderByStartedAtDesc(
            UUID userId, Instant fromInclusive, Instant toExclusive, Limit limit);

    /**
     * 세션 요약에 필요한 종목·세트 개수만 한 번에 센다. 세션 트리를 통째로 읽지 않으려고 별도 조회로 둔다.
     * 종목이 없는 세션은 결과에 나오지 않으므로 호출부에서 0으로 채운다.
     */
    @Query("""
            select we.workout.id as workoutId,
                   count(distinct we.id) as exerciseCount,
                   count(s.id) as setCount
            from WorkoutExercise we
              left join we.sets s
            where we.workout.id in :workoutIds
            group by we.workout.id
            """)
    List<WorkoutCounts> countExercisesAndSetsByWorkoutIds(Collection<UUID> workoutIds);

    /** 종목 1개의 수행 세트를 세션 중첩 없이 평탄하게 조회한다. 최신순으로 자르므로 정렬은 내림차순이다. */
    @Query("""
            select s
            from WorkoutSet s
              join fetch s.workoutExercise we
              join fetch we.workout w
            where w.userId = :userId
              and we.exerciseId = :exerciseId
              and w.startedAt >= :fromInclusive
              and w.startedAt < :toExclusive
            order by w.startedAt desc, s.orderIndex desc
            """)
    List<WorkoutSet> findSetsByUserIdAndExerciseId(
            UUID userId, UUID exerciseId, Instant fromInclusive, Instant toExclusive, Limit limit);

    Optional<Workout> findById(UUID id);

    Workout save(Workout workout);

    void delete(Workout workout);

    void flush();

    interface WorkoutCounts {

        UUID getWorkoutId();

        long getExerciseCount();

        long getSetCount();
    }
}
