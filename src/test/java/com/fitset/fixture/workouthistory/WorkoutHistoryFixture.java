package com.fitset.fixture.workouthistory;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workouthistory.domain.WorkoutHistory;
import com.fitset.workouthistory.domain.WorkoutHistoryExercise;
import com.fitset.workouthistory.dto.WorkoutHistoryCommitRequest.InnerExerciseRequest;
import com.fitset.workouthistory.dto.WorkoutHistoryCommitRequest.InnerSetRequest;
import com.fitset.workouthistory.dto.WorkoutHistoryCommitRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class WorkoutHistoryFixture {

    public static final Instant STARTED_AT = Instant.parse("2026-07-03T09:00:00Z");
    public static final Instant ENDED_AT = Instant.parse("2026-07-03T10:05:00Z");

    private WorkoutHistoryFixture() {}

    public static WorkoutHistory benchHistory(UUID userId, UUID workoutTemplateId, Exercise exercise) {
        return benchHistory(userId, workoutTemplateId, exercise, STARTED_AT, ENDED_AT);
    }

    public static WorkoutHistory benchHistory(
            UUID userId,
            UUID workoutTemplateId,
            Exercise exercise,
            Instant startedAt,
            Instant endedAt
    ) {
        WorkoutHistory workoutHistory = WorkoutHistory.create(userId, workoutTemplateId, startedAt, endedAt, 3600);
        WorkoutHistoryExercise added = workoutHistory.addExercise(exercise.getId());
        added.addSet(new BigDecimal("60.00"), 10, 45, 90);
        added.addSet(new BigDecimal("60.00"), 8, 40, 0);
        return workoutHistory;
    }

    public static WorkoutHistoryCommitRequest benchHistoryRequest(UUID workoutTemplateId, UUID exerciseId) {
        return benchHistoryRequest(workoutTemplateId, exerciseId, STARTED_AT, ENDED_AT);
    }

    public static WorkoutHistoryCommitRequest benchHistoryRequest(
            UUID workoutTemplateId,
            UUID exerciseId,
            Instant startedAt,
            Instant endedAt
    ) {
        return new WorkoutHistoryCommitRequest(workoutTemplateId, startedAt, endedAt, 3600,
                List.of(new InnerExerciseRequest(exerciseId, List.of(
                        new InnerSetRequest(new BigDecimal("60.00"), 10, 45, 90),
                        new InnerSetRequest(new BigDecimal("60.00"), 8, 40, 0)))));
    }
}
