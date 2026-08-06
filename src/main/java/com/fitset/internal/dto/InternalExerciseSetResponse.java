package com.fitset.internal.dto;

import com.fitset.workout.domain.WorkoutSet;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * 종목 1개의 수행 세트 1건. 세션 중첩 없이 평탄하게 주고, 같은 세션 묶기는 workoutId·performedAt 으로 AI 서버가 한다.
 *
 * @param performedAt 세션 시작 시각 — 차트 x축 기준
 */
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
