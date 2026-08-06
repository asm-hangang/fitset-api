package com.fitset.internal.dto;

import com.fitset.workout.domain.Workout;
import java.time.Instant;
import java.util.UUID;

/** @param activeDurationSeconds 휴식·이탈을 뺀 순수 운동 시간이라 endedAt−startedAt(경과 시간)과 다르다. */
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
