package com.fitset.fixture.workout;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.domain.Workout;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.UUID;

/** 워크아웃 도메인 영속화 전담. 픽스처가 만든 객체를 저장한다. */
public final class WorkoutPersister {

    private WorkoutPersister() {}

    public static Workout persistBenchWorkout(EntityManager em, UUID userId, Exercise exercise) {
        return persistBenchWorkout(em, userId, null, exercise);
    }

    public static Workout persistBenchWorkout(
            EntityManager em, UUID userId, UUID routineId, Exercise exercise) {
        return persistBenchWorkoutAt(
                em, userId, routineId, exercise, WorkoutFixture.STARTED_AT, WorkoutFixture.ENDED_AT);
    }

    // 종목은 앞선 영속화에서 detach 됐을 수 있어 다시 붙인다.
    public static Workout persistBenchWorkoutAt(
            EntityManager em, UUID userId, UUID routineId, Exercise exercise, Instant startedAt, Instant endedAt) {
        Exercise managed = em.find(Exercise.class, exercise.getId());

        Workout workout = WorkoutFixture.benchWorkout(userId, routineId, managed, startedAt, endedAt);
        em.persist(workout);

        em.flush();
        em.clear();
        return workout;
    }
}
