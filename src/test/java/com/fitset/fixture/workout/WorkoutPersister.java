package com.fitset.fixture.workout;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.domain.Workout;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.UUID;

public final class WorkoutPersister {

    private WorkoutPersister() {}

    public static Workout persistBenchWorkout(EntityManager em, UUID userId, Exercise exercise) {
        return persistBenchWorkout(em, userId, null, exercise);
    }

    public static Workout persistBenchWorkout(
            EntityManager em,
            UUID userId,
            UUID routineId,
            Exercise exercise
    ) {
        return persistBenchWorkoutAt(
                em, userId, routineId, exercise, WorkoutFixture.STARTED_AT, WorkoutFixture.ENDED_AT);
    }

    public static Workout persistBenchWorkoutAt(
            EntityManager em,
            UUID userId,
            UUID routineId,
            Exercise exercise,
            Instant startedAt,
            Instant endedAt
    ) {
        Workout workout = WorkoutFixture.benchWorkout(userId, routineId, exercise, startedAt, endedAt);
        em.persist(workout);

        em.flush();
        em.clear();
        return workout;
    }
}
