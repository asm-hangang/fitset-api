package com.fitset.fixture.training;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseType;
import com.fitset.core.exercise.domain.Exercises;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.training.domain.HeartRateBar;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutExercise;
import com.fitset.core.training.domain.WorkoutHeartRate;
import com.fitset.core.training.domain.WorkoutPeriod;
import com.fitset.core.training.dto.CreateWorkoutRequest;
import com.fitset.core.training.dto.WorkoutExerciseRequest;
import com.fitset.fixture.exercise.ExerciseFixture;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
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

    public static WorkoutPeriod period() {
        return new WorkoutPeriod(STARTED_AT, ENDED_AT, ACTIVE_DURATION_SECONDS, ENDED_AT);
    }

    public static WorkoutExercise.Spec weightedExercise(UUID exerciseId, String weight, int reps, int sets) {
        var set = new WorkoutExercise.SetSpec(new BigDecimal(weight), reps, null, 90);
        return new WorkoutExercise.Spec(exerciseId, ExerciseType.WEIGHT_AND_REPS, Collections.nCopies(sets, set));
    }

    public static Workout workoutWith(WorkoutExercise.Spec... exercises) {
        return new Workout(UUID.randomUUID(), UUID.randomUUID(), null, period(), List.of(exercises));
    }

    public static WorkoutExercise.Spec dips(UUID exerciseId) {
        return new WorkoutExercise.Spec(
                exerciseId, ExerciseType.REPS_ONLY, List.of(new WorkoutExercise.SetSpec(null, 12, null, 60)));
    }

    /** 막대 40개 중 마지막 칸은 잰 값이 없어 비어 있다. */
    public static CreateWorkoutRequest.HeartRateRequest heartRateRequest() {
        List<CreateWorkoutRequest.BarRequest> bars =
                new ArrayList<>(Collections.nCopies(40, new CreateWorkoutRequest.BarRequest(120, 150)));
        bars.set(39, null);

        return new CreateWorkoutRequest.HeartRateRequest(AVERAGE_BPM, MAX_BPM, bars, ZONE_SECONDS);
    }

    public static WorkoutHeartRate heartRate(Workout workout) {
        List<HeartRateBar> bars = new ArrayList<>(Collections.nCopies(40, new HeartRateBar(120, 150)));
        bars.set(39, null);

        workout.recordHeartRate(AVERAGE_BPM, MAX_BPM, bars, ZONE_SECONDS);

        return Objects.requireNonNull(workout.heartRate());
    }

    public static CreateWorkoutRequest benchWorkoutRequest(UUID routineId, UUID exerciseId) {
        return benchWorkoutRequest(routineId, exerciseId, STARTED_AT, ENDED_AT);
    }

    public static CreateWorkoutRequest benchWorkoutRequest(
            UUID routineId, UUID exerciseId, Instant startedAt, Instant endedAt) {
        return benchWorkoutRequest(
                routineId,
                exerciseId,
                startedAt,
                endedAt,
                null,
                new CreateWorkoutRequest.FeedRequest(null, FeedVisibility.PUBLIC, false, null));
    }

    public static CreateWorkoutRequest benchWorkoutRequest(
            UUID exerciseId, FeedVisibility visibility, boolean hideWeight) {
        return benchWorkoutRequest(
                null,
                exerciseId,
                STARTED_AT,
                ENDED_AT,
                null,
                new CreateWorkoutRequest.FeedRequest(null, visibility, hideWeight, null));
    }

    public static CreateWorkoutRequest benchWorkoutRequestWithHeartRate(UUID exerciseId, boolean hideHeartRate) {
        return benchWorkoutRequest(
                null,
                exerciseId,
                STARTED_AT,
                ENDED_AT,
                heartRateRequest(),
                new CreateWorkoutRequest.FeedRequest(null, FeedVisibility.PUBLIC, false, hideHeartRate));
    }

    private static CreateWorkoutRequest benchWorkoutRequest(
            UUID routineId,
            UUID exerciseId,
            Instant startedAt,
            Instant endedAt,
            CreateWorkoutRequest.HeartRateRequest heartRate,
            CreateWorkoutRequest.FeedRequest feed) {
        return new CreateWorkoutRequest(
                UUID.randomUUID(),
                routineId,
                startedAt,
                endedAt,
                ACTIVE_DURATION_SECONDS,
                List.of(new WorkoutExerciseRequest(
                        exerciseId,
                        List.of(
                                new WorkoutExerciseRequest.SetRequest(new BigDecimal("60.00"), 10, 45, 90),
                                new WorkoutExerciseRequest.SetRequest(new BigDecimal("60.00"), 8, 40, 0)))),
                heartRate,
                feed);
    }

    /** 프로덕션과 같은 길(요청 DTO → 엔티티)로 만든 저장 전 벤치프레스 기록. */
    public static Workout benchWorkoutEntity(UUID userId, UUID routineId, UUID exerciseId) {
        return benchWorkoutEntity(userId, routineId, exerciseId, STARTED_AT, ENDED_AT);
    }

    public static Workout benchWorkoutEntity(
            UUID userId, UUID routineId, UUID exerciseId, Instant startedAt, Instant endedAt) {
        return toWorkout(userId, benchWorkoutRequest(routineId, exerciseId, startedAt, endedAt));
    }

    /** 맨몸 종목은 weight 를 비워 둔다. 중량 볼륨이 쌓이지 않는 기록이 필요한 자리가 쓴다. */
    public static Workout bodyweightWorkoutEntity(UUID userId, Exercise exercise, Instant startedAt, Instant endedAt) {
        Workout workout = new Workout(
                userId,
                UUID.randomUUID(),
                null,
                new WorkoutPeriod(startedAt, endedAt, ACTIVE_DURATION_SECONDS, endedAt),
                List.of(new WorkoutExercise.Spec(
                        exercise.getId(),
                        exercise.getExerciseType(),
                        List.of(new WorkoutExercise.SetSpec(null, 10, null, 60)))));

        return workout;
    }

    /** 저장된 것처럼 기록과 세트에 id 가 심긴 벤치프레스 기록. */
    public static Workout benchWorkout(UUID userId, UUID workoutId, UUID routineId, UUID exerciseId) {
        Workout workout = toWorkout(userId, benchWorkoutRequest(routineId, exerciseId));
        ReflectionTestUtils.setField(workout, "id", workoutId);
        workout.getExercises().forEach(exercise -> exercise.getSets()
                .forEach(set -> ReflectionTestUtils.setField(set, "id", UUID.randomUUID())));

        return workout;
    }

    /** 요청의 종목을 모두 중량·횟수 종목으로 보고 저장 직전의 기록 애그리거트로 만든다. */
    public static Workout toWorkout(UUID userId, CreateWorkoutRequest request) {
        List<Exercise> exercises = request.exerciseIds().stream()
                .map(exerciseId -> ExerciseFixture.benchPressEntity(exerciseId, UUID.randomUUID()))
                .toList();

        return request.toWorkout(userId, new Exercises(exercises), request.endedAt());
    }
}
