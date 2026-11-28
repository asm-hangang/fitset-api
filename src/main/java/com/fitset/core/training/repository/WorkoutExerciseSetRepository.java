package com.fitset.core.training.repository;

import com.fitset.core.training.domain.ExerciseLoad;
import com.fitset.core.training.domain.WorkoutExerciseSet;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkoutExerciseSetRepository extends JpaRepository<WorkoutExerciseSet, UUID> {

    @Query("""
            select ranked.id
            from (
                select s.id as id,
                       row_number() over (
                           partition by s.exerciseId
                           order by s.recordValue desc, s.createdAt asc, s.id asc) as recordRank
                from WorkoutExerciseSet s join s.workoutExercise e join e.workout w
                where s.userId = :userId and s.exerciseId in :exerciseIds
                  and s.recordValue is not null and w.deletedAt is null
            ) ranked
            where ranked.recordRank = 1""")
    List<UUID> findPersonalRecordIdsByUserIdAndExerciseIdIn(
            @Param("userId") UUID userId,
            @Param("exerciseIds") Collection<UUID> exerciseIds
    );

    @Query("""
            select new com.fitset.core.training.domain.ExerciseLoad(s.exerciseId, w.endedAt, count(s))
            from WorkoutExerciseSet s join s.workoutExercise e join e.workout w
            where w.userId = :userId and w.endedAt between :from and :to and w.deletedAt is null
            group by w.id, w.endedAt, s.exerciseId""")
    List<ExerciseLoad> findExerciseLoadsByUserIdAndEndedAtBetween(
            @Param("userId") UUID userId,
            @Param("from") Instant from,
            @Param("to") Instant to
    );
}
