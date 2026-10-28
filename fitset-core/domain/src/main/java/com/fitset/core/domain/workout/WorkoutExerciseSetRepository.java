package com.fitset.core.domain.workout;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface WorkoutExerciseSetRepository extends Repository<WorkoutExerciseSet, UUID> {

    Optional<WorkoutExerciseSet>
    findFirstByUserIdAndExerciseIdAndRecordValueIsNotNullAndWorkoutExerciseWorkoutDeletedAtIsNullOrderByRecordValueDescCreatedAtAscIdAsc(
            UUID userId,
            UUID exerciseId
    );
}
