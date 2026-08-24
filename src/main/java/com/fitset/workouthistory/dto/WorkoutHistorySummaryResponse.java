package com.fitset.workouthistory.dto;

import com.fitset.workouthistory.domain.WorkoutHistory;
import java.time.Instant;
import java.util.UUID;

public record WorkoutHistorySummaryResponse(
        UUID id,
        Instant startedAt,
        Instant endedAt,
        int pauseSeconds,
        int activeDurationSeconds,
        int exerciseCount
) {

    public static WorkoutHistorySummaryResponse from(WorkoutHistory workoutHistory) {
        return new WorkoutHistorySummaryResponse(
                workoutHistory.getId(),
                workoutHistory.getStartedAt(),
                workoutHistory.getEndedAt(),
                workoutHistory.getPauseSeconds(),
                workoutHistory.activeDurationSeconds(),
                workoutHistory.exerciseCount());
    }
}
