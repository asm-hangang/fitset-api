package com.fitset.core.domain.fixture.workout;

import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.workout.Workout;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.UUID;

public final class WorkoutPersister {

    private WorkoutPersister() {}

    public static UUID persistBenchWorkoutAt(
            EntityManager em,
            UUID userId,
            Exercise exercise,
            Instant startedAt,
            Instant endedAt
    ) {
        return persistBenchWorkoutAt(em, userId, null, exercise, startedAt, endedAt);
    }

    public static UUID persistBenchWorkoutAt(
            EntityManager em,
            UUID userId,
            UUID routineId,
            Exercise exercise,
            Instant startedAt,
            Instant endedAt
    ) {
        Workout workout = WorkoutFixture.benchWorkout(userId, routineId, exercise.getId(), startedAt, endedAt);
        em.persist(workout);
        em.flush();
        em.clear();
        return workout.getId();
    }

    public static void deleteWorkout(EntityManager em, UUID workoutId) {
        em.find(Workout.class, workoutId).delete();
        em.flush();
        em.clear();
    }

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
        em.persist(workout);
        em.flush();
        em.clear();
    }
}
