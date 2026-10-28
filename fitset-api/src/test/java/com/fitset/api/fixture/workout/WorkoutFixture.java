package com.fitset.api.fixture.workout;

import com.fitset.api.workout.CreateWorkoutUseCase;
import com.fitset.api.workout.controller.dto.CreateWorkoutRequest;
import com.fitset.api.workout.mapper.CreateWorkoutMapper;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.exercise.ExerciseFixture;
import com.fitset.core.domain.social.feed.FeedVisibility;
import com.fitset.core.domain.workout.HeartRateBar;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutHeartRate;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.springframework.test.util.ReflectionTestUtils;

public final class WorkoutFixture {

    public static final Instant STARTED_AT = Instant.parse("2026-07-03T09:00:00Z");
    public static final Instant ENDED_AT = Instant.parse("2026-07-03T10:05:00Z");
    public static final int ACTIVE_DURATION_SECONDS = 3600;
    public static final int AVERAGE_BPM = 135;
    public static final int MAX_BPM = 190;
    public static final List<Integer> ZONE_SECONDS = List.of(0, 600, 1800, 900, 300);

    private WorkoutFixture() {}

    /** 막대 40개 중 마지막 칸은 잰 값이 없어 비어 있다. */
    public static CreateWorkoutUseCase.Input.HeartRate heartRateRequest() {
        List<CreateWorkoutUseCase.Input.HeartRate.Bar> bars =
                new ArrayList<>(Collections.nCopies(40, new CreateWorkoutUseCase.Input.HeartRate.Bar(120, 150)));
        bars.set(39, null);

        return new CreateWorkoutUseCase.Input.HeartRate(AVERAGE_BPM, MAX_BPM, bars, ZONE_SECONDS);
    }

    public static WorkoutHeartRate heartRate(Workout workout) {
        List<HeartRateBar> bars = new ArrayList<>(Collections.nCopies(40, new HeartRateBar(120, 150)));
        bars.set(39, null);

        return new WorkoutHeartRate(workout, AVERAGE_BPM, MAX_BPM, bars, ZONE_SECONDS);
    }

    public static CreateWorkoutRequest benchWorkoutRequest(UUID routineId, UUID exerciseId) {
        return benchWorkoutRequest(routineId, exerciseId, STARTED_AT, ENDED_AT);
    }

    public static CreateWorkoutRequest benchWorkoutRequest(
            UUID routineId,
            UUID exerciseId,
            Instant startedAt,
            Instant endedAt
    ) {
        return benchWorkoutRequest(routineId, exerciseId, startedAt, endedAt, null,
                new CreateWorkoutUseCase.Input.Feed(null, FeedVisibility.PUBLIC, false, null));
    }

    public static CreateWorkoutRequest benchWorkoutRequest(
            UUID exerciseId,
            FeedVisibility visibility,
            boolean hideWeight
    ) {
        return benchWorkoutRequest(null, exerciseId, STARTED_AT, ENDED_AT, null,
                new CreateWorkoutUseCase.Input.Feed(null, visibility, hideWeight, null));
    }

    public static CreateWorkoutRequest benchWorkoutRequestWithHeartRate(UUID exerciseId, boolean hideHeartRate) {
        return benchWorkoutRequest(null, exerciseId, STARTED_AT, ENDED_AT, heartRateRequest(),
                new CreateWorkoutUseCase.Input.Feed(null, FeedVisibility.PUBLIC, false, hideHeartRate));
    }

    private static CreateWorkoutRequest benchWorkoutRequest(
            UUID routineId,
            UUID exerciseId,
            Instant startedAt,
            Instant endedAt,
            CreateWorkoutUseCase.Input.HeartRate heartRate,
            CreateWorkoutUseCase.Input.Feed feed
    ) {
        return new CreateWorkoutRequest(UUID.randomUUID(), routineId, startedAt, endedAt, ACTIVE_DURATION_SECONDS,
                List.of(new CreateWorkoutUseCase.Input.Exercise(exerciseId, List.of(
                        new CreateWorkoutUseCase.Input.Exercise.Set(new BigDecimal("60.00"), 10, 45, 90),
                        new CreateWorkoutUseCase.Input.Exercise.Set(new BigDecimal("60.00"), 8, 40, 0)))),
                heartRate,
                feed);
    }

    /** 프로덕션과 같은 길(요청 DTO → 엔티티)로 만든 저장 전 벤치프레스 기록. */
    public static Workout benchWorkoutEntity(UUID userId, UUID routineId, UUID exerciseId) {
        return benchWorkoutEntity(userId, routineId, exerciseId, STARTED_AT, ENDED_AT);
    }

    public static Workout benchWorkoutEntity(
            UUID userId,
            UUID routineId,
            UUID exerciseId,
            Instant startedAt,
            Instant endedAt
    ) {
        return toWorkout(benchWorkoutRequest(routineId, exerciseId, startedAt, endedAt).toInput(userId));
    }

    public static Workout bodyweightWorkoutEntity(UUID userId, Exercise exercise, Instant startedAt, Instant endedAt) {
        return com.fitset.core.domain.fixture.workout.WorkoutFixture.bodyweightWorkout(userId, exercise, startedAt, endedAt);
    }

    /** 저장된 것처럼 기록과 세트에 id 가 심긴 벤치프레스 기록. */
    public static Workout benchWorkout(UUID userId, UUID workoutId, UUID routineId, UUID exerciseId) {
        Workout workout = toWorkout(benchWorkoutRequest(routineId, exerciseId).toInput(userId));
        ReflectionTestUtils.setField(workout, "id", workoutId);
        workout.getExercises().forEach(exercise -> exercise.getSets()
                .forEach(set -> ReflectionTestUtils.setField(set, "id", UUID.randomUUID())));

        return workout;
    }

    /** 요청의 종목을 모두 중량·횟수 종목으로 보고 저장 직전의 기록 애그리거트로 만든다. */
    public static Workout toWorkout(CreateWorkoutUseCase.Input input) {
        List<Exercise> exercises = input.exercises().stream()
                .map(CreateWorkoutUseCase.Input.Exercise::exerciseId)
                .distinct()
                .map(exerciseId -> ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID()))
                .toList();

        return CreateWorkoutMapper.toWorkout(input, exercises);
    }
}
