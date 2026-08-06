package com.fitset.internal.dto;

import com.fitset.workout.domain.WorkoutSet;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** @param performedAt 세트 시각이 아니라 그 세트가 속한 세션의 시작 시각이다 — 차트 x축 기준. */
public record InternalExerciseSetResponse(
        UUID workoutId,
        Instant performedAt,
        int orderIndex,
        BigDecimal weight,
        int reps,
        int durationSeconds,
        int restSeconds) {

    public static InternalExerciseSetResponse from(WorkoutSet set) {
        return new InternalExerciseSetResponse(
                set.getWorkoutExercise().getWorkout().getId(),
                set.getWorkoutExercise().getWorkout().getStartedAt(),
                set.getOrderIndex(),
                set.getWeight(),
                set.getReps(),
                set.getDurationSeconds(),
                set.getRestSeconds());
    }
}
