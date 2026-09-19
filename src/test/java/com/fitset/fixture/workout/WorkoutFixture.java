package com.fitset.fixture.workout;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.domain.WorkoutExerciseSet;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.dto.WorkoutCommitRequest.InnerExerciseRequest;
import com.fitset.workout.dto.WorkoutCommitRequest.InnerSetRequest;
import com.fitset.workout.dto.WorkoutCommitRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class WorkoutFixture {

    public static final Instant STARTED_AT = Instant.parse("2026-07-03T09:00:00Z");
    public static final Instant ENDED_AT = Instant.parse("2026-07-03T10:05:00Z");
    public static final int ACTIVE_DURATION_SECONDS = 3600;

    private WorkoutFixture() {}

    public static Workout benchWorkout(UUID userId, UUID workoutTemplateId, Exercise exercise) {
        return benchWorkout(userId, workoutTemplateId, exercise, STARTED_AT, ENDED_AT);
    }

    public static Workout benchWorkout(
            UUID userId,
            UUID workoutTemplateId,
            Exercise exercise,
            Instant startedAt,
            Instant endedAt
    ) {
        return new Workout(null, userId, workoutTemplateId, startedAt, endedAt, ACTIVE_DURATION_SECONDS,
                List.of(new WorkoutExercise(null, exercise, List.of(
                        new WorkoutExerciseSet(null, new BigDecimal("60.00"), 10, 45, 90),
                        new WorkoutExerciseSet(null, new BigDecimal("60.00"), 8, 40, 0)))));
    }

    public static WorkoutCommitRequest benchWorkoutRequest(UUID workoutTemplateId, UUID exerciseId) {
        return benchWorkoutRequest(workoutTemplateId, exerciseId, STARTED_AT, ENDED_AT);
    }

    public static WorkoutCommitRequest benchWorkoutRequest(
            UUID workoutTemplateId,
            UUID exerciseId,
            Instant startedAt,
            Instant endedAt
    ) {
        return new WorkoutCommitRequest(workoutTemplateId, startedAt, endedAt, ACTIVE_DURATION_SECONDS,
                List.of(new InnerExerciseRequest(exerciseId, List.of(
                        new InnerSetRequest(new BigDecimal("60.00"), 10, 45, 90),
                        new InnerSetRequest(new BigDecimal("60.00"), 8, 40, 0)))));
    }
}
