package com.fitset.fixture.workout;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExercise;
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

    private WorkoutFixture() {}

    public static Workout benchWorkout(UUID userId, UUID routineId, Exercise exercise) {
        return benchWorkout(userId, routineId, exercise, STARTED_AT, ENDED_AT);
    }

    public static Workout benchWorkout(
            UUID userId,
            UUID routineId,
            Exercise exercise,
            Instant startedAt,
            Instant endedAt
    ) {
        Workout workout = Workout.create(userId, routineId, startedAt, endedAt, 3600);
        WorkoutExercise added = workout.addExercise(exercise.getId());
        added.addSet(new BigDecimal("60.00"), 10, 45, 90);
        added.addSet(new BigDecimal("60.00"), 8, 40, 0);
        return workout;
    }

    public static WorkoutCommitRequest benchWorkoutRequest(UUID routineId, UUID exerciseId) {
        return benchWorkoutRequest(routineId, exerciseId, STARTED_AT, ENDED_AT);
    }

    public static WorkoutCommitRequest benchWorkoutRequest(
            UUID routineId,
            UUID exerciseId,
            Instant startedAt,
            Instant endedAt
    ) {
        return new WorkoutCommitRequest(routineId, startedAt, endedAt, 3600,
                List.of(new InnerExerciseRequest(exerciseId, List.of(
                        new InnerSetRequest(new BigDecimal("60.00"), 10, 45, 90),
                        new InnerSetRequest(new BigDecimal("60.00"), 8, 40, 0)))));
    }
}
