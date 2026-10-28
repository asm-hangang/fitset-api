package com.fitset.core.domain.fixture.workout;

import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutExercise;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class WorkoutFixture {

    public static final Instant STARTED_AT = Instant.parse("2026-07-03T09:00:00Z");
    public static final Instant ENDED_AT = Instant.parse("2026-07-03T10:05:00Z");
    public static final int ACTIVE_DURATION_SECONDS = 3600;

    private WorkoutFixture() {}

    public static Workout benchWorkout(UUID userId, UUID exerciseId) {
        return benchWorkout(userId, exerciseId, STARTED_AT, ENDED_AT);
    }

    /** 앱이 기록을 저장할 때와 같은 애그리거트 메서드로 만든 벤치프레스 두 세트 기록. */
    public static Workout benchWorkout(UUID userId, UUID exerciseId, Instant startedAt, Instant endedAt) {
        return benchWorkout(userId, null, exerciseId, startedAt, endedAt);
    }

    public static Workout benchWorkout(
            UUID userId,
            UUID routineId,
            UUID exerciseId,
            Instant startedAt,
            Instant endedAt
    ) {
        Workout workout = new Workout(userId, UUID.randomUUID(), routineId, startedAt, endedAt, ACTIVE_DURATION_SECONDS);
        WorkoutExercise exercise = workout.addExercise(exerciseId);
        exercise.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60.00"), 10, 45, 90);
        exercise.addSet(ExerciseType.WEIGHT_AND_REPS, new BigDecimal("60.00"), 8, 40, 0);
        return workout;
    }

    /** 맨몸 종목은 weight 를 비워 둔다. 중량 볼륨이 쌓이지 않는 기록이 필요한 자리가 쓴다. */
    public static Workout bodyweightWorkout(UUID userId, Exercise exercise, Instant startedAt, Instant endedAt) {
        Workout workout = new Workout(userId, UUID.randomUUID(), null, startedAt, endedAt, ACTIVE_DURATION_SECONDS);
        workout.addExercise(exercise.getId()).addSet(exercise.getExerciseType(), null, 10, null, 60);
        return workout;
    }
}
