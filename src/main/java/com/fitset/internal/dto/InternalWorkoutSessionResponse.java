package com.fitset.internal.dto;

import com.fitset.workout.domain.Workout;
import java.time.Instant;
import java.util.UUID;

/**
 * 세션 요약 1건. 종목·세트 트리 없이 메타만 담아 수개월치도 가볍게 받도록 한다.
 *
 * @param activeDurationSeconds 순수 운동 시간(휴식·이탈 제외) — endedAt−startedAt(경과 시간)과 다르다
 */
public record InternalWorkoutSessionResponse(
        UUID id,
        UUID routineId,
        Instant startedAt,
        Instant endedAt,
        int activeDurationSeconds,
        long exerciseCount,
        long setCount) {

    public static InternalWorkoutSessionResponse of(Workout workout, long exerciseCount, long setCount) {
        return new InternalWorkoutSessionResponse(
                workout.getId(),
                workout.getRoutineId(),
                workout.getStartedAt(),
                workout.getEndedAt(),
                workout.getActiveDurationSeconds(),
                exerciseCount,
                setCount);
    }
}
