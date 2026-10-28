package com.fitset.api.fixture.workout;

import com.fitset.api.workout.CreateWorkoutUseCase;
import com.fitset.api.workout.mapper.CreateWorkoutMapper;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.workout.Workout;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.UUID;

public final class WorkoutPersister {

    private WorkoutPersister() {}

    public static UUID persistBenchWorkout(EntityManager em, UUID userId, Exercise exercise) {
        return persistBenchWorkout(em, userId, null, exercise);
    }

    public static UUID persistBenchWorkout(
            EntityManager em,
            UUID userId,
            UUID routineId,
            Exercise exercise
    ) {
        return persistBenchWorkoutAt(
                em, userId, routineId, exercise, WorkoutFixture.STARTED_AT, WorkoutFixture.ENDED_AT);
    }

    public static UUID persistBenchWorkoutAt(
            EntityManager em,
            UUID userId,
            UUID routineId,
            Exercise exercise,
            Instant startedAt,
            Instant endedAt
    ) {
        return persist(em, WorkoutFixture.toWorkout(WorkoutFixture
                .benchWorkoutRequest(routineId, exercise.getId(), startedAt, endedAt)
                .toInput(userId)));
    }

    /** 맨몸 종목은 weight 를 비워 둔다. 중량 볼륨이 쌓이지 않는 기록이 필요한 자리가 쓴다. */
    public static void persistBodyweightWorkoutAt(
            EntityManager em,
            UUID userId,
            Exercise exercise,
            Instant startedAt,
            Instant endedAt
    ) {
        Workout workout = new Workout(
                userId, UUID.randomUUID(), null, startedAt, endedAt, WorkoutFixture.ACTIVE_DURATION_SECONDS);
        workout.addExercise(exercise.getId()).addSet(exercise.getExerciseType(), null, 10, null, 60);

        persist(em, workout);
    }

    /** 워치 심박 요약과 공개 피드를 함께 심는다. 프로덕션과 같은 길(요청 DTO → 엔티티)로 만든다. */
    public static UUID persistBenchWorkoutWithHeartRate(
            EntityManager em,
            UUID userId,
            Exercise exercise,
            boolean hideHeartRate
    ) {
        CreateWorkoutUseCase.Input input = WorkoutFixture.benchWorkoutRequestWithHeartRate(exercise.getId(), hideHeartRate)
                .toInput(userId);
        Workout workout = WorkoutFixture.toWorkout(input);
        em.persist(workout);
        CreateWorkoutMapper.toHeartRate(input, workout).ifPresent(em::persist);
        em.persist(CreateWorkoutMapper.toFeed(input, workout));
        em.flush();
        em.clear();

        return workout.getId();
    }

    public static void deleteWorkout(EntityManager em, UUID workoutId) {
        em.find(Workout.class, workoutId).delete();
        em.flush();
        em.clear();
    }

    private static UUID persist(EntityManager em, Workout workout) {
        em.persist(workout);
        em.flush();
        em.clear();

        return workout.getId();
    }
}
