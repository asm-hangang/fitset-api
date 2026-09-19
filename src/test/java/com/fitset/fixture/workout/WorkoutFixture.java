package com.fitset.fixture.workout;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.domain.NewWorkout;
import com.fitset.workout.domain.NewWorkout.NewWorkoutExercise;
import com.fitset.workout.domain.NewWorkout.NewWorkoutSet;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.domain.WorkoutExerciseSet;
import com.fitset.workout.dto.CreateWorkoutRequest;
import com.fitset.workout.dto.CreateWorkoutRequest.InnerExerciseRequest;
import com.fitset.workout.dto.CreateWorkoutRequest.InnerSetRequest;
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
        return new Workout(UUID.randomUUID(), userId, workoutTemplateId, STARTED_AT, ENDED_AT,
                ACTIVE_DURATION_SECONDS,
                List.of(new WorkoutExercise(UUID.randomUUID(), exercise.getId(), List.of(
                        new WorkoutExerciseSet(UUID.randomUUID(), new BigDecimal("60.00"), 10, 45, 90),
                        new WorkoutExerciseSet(UUID.randomUUID(), new BigDecimal("60.00"), 8, 40, 0)))));
    }

    public static NewWorkout benchNewWorkout(UUID userId, UUID workoutTemplateId, Exercise exercise) {
        return benchNewWorkout(userId, workoutTemplateId, exercise, STARTED_AT, ENDED_AT);
    }

    public static NewWorkout benchNewWorkout(
            UUID userId,
            UUID workoutTemplateId,
            Exercise exercise,
            Instant startedAt,
            Instant endedAt
    ) {
        return new NewWorkout(userId, workoutTemplateId, startedAt, endedAt, ACTIVE_DURATION_SECONDS,
                List.of(new NewWorkoutExercise(exercise.getId(), List.of(
                        new NewWorkoutSet(new BigDecimal("60.00"), 10, 45, 90),
                        new NewWorkoutSet(new BigDecimal("60.00"), 8, 40, 0)))));
    }

    public static CreateWorkoutRequest benchWorkoutRequest(UUID workoutTemplateId, UUID exerciseId) {
        return benchWorkoutRequest(workoutTemplateId, exerciseId, STARTED_AT, ENDED_AT);
    }

    public static CreateWorkoutRequest benchWorkoutRequest(
            UUID workoutTemplateId,
            UUID exerciseId,
            Instant startedAt,
            Instant endedAt
    ) {
        return new CreateWorkoutRequest(workoutTemplateId, startedAt, endedAt, ACTIVE_DURATION_SECONDS,
                List.of(new InnerExerciseRequest(exerciseId, List.of(
                        new InnerSetRequest(new BigDecimal("60.00"), 10, 45, 90),
                        new InnerSetRequest(new BigDecimal("60.00"), 8, 40, 0)))));
    }
}
