package com.fitset.fixture.workout;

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

    public static CreateWorkoutRequest benchWorkoutRequest(UUID workoutTemplateId, UUID exerciseId) {
        return benchWorkoutRequest(workoutTemplateId, exerciseId, STARTED_AT, ENDED_AT);
    }

    public static CreateWorkoutRequest benchWorkoutRequest(
            UUID workoutTemplateId,
            UUID exerciseId,
            Instant startedAt,
            Instant endedAt
    ) {
        return new CreateWorkoutRequest(UUID.randomUUID(), workoutTemplateId, startedAt, endedAt, ACTIVE_DURATION_SECONDS,
                List.of(new InnerExerciseRequest(exerciseId, List.of(
                        new InnerSetRequest(new BigDecimal("60.00"), 10, 45, 90),
                        new InnerSetRequest(new BigDecimal("60.00"), 8, 40, 0)))));
    }
}
