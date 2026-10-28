package com.fitset.admin.fixture.workout;

import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.workout.WorkoutFixture;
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
        Workout workout = WorkoutFixture.benchWorkout(userId, exercise.getId(), startedAt, endedAt);
        em.persist(workout);
        em.flush();
        em.clear();
        return workout.getId();
    }
}
