package com.fitset.domain.training.workout.repository;

import com.fitset.domain.training.recovery.ExerciseLoad;
import com.fitset.domain.training.workout.domain.WorkoutExerciseSet;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkoutExerciseSetRepository extends JpaRepository<WorkoutExerciseSet, UUID> {

    Optional<WorkoutExerciseSet>
    findFirstByUserIdAndExerciseIdAndRecordValueIsNotNullAndWorkoutExerciseWorkoutDeletedAtIsNullOrderByRecordValueDescCreatedAtAscIdAsc(
            UUID userId,
            UUID exerciseId
    );

    @Query("""
            select new com.fitset.domain.training.recovery.ExerciseLoad(s.exerciseId, w.endedAt, count(s))
            from WorkoutExerciseSet s join s.workoutExercise e join e.workout w
            where w.userId = :userId and w.endedAt between :from and :to and w.deletedAt is null
            group by w.id, w.endedAt, s.exerciseId""")
    List<ExerciseLoad> findExerciseLoadsByUserIdAndEndedAtBetween(
            @Param("userId") UUID userId,
            @Param("from") Instant from,
            @Param("to") Instant to
    );
}
