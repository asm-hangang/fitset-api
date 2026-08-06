package com.fitset.fixture.workout;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExercisePlan;
import com.fitset.workout.domain.WorkoutSetPlan;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class WorkoutFixture {

    private WorkoutFixture() {}

    public static Workout persistBenchWorkout(EntityManager em, UUID userId, Exercise exercise) {
        return persistBenchWorkout(em, userId, null, exercise);
    }

    public static Workout persistBenchWorkout(EntityManager em, UUID userId, UUID routineId, Exercise exercise) {
        return persistBenchWorkoutAt(
                em, userId, routineId, exercise,
                Instant.parse("2026-07-03T09:00:00Z"), Instant.parse("2026-07-03T10:05:00Z"));
    }

    public static Workout persistBenchWorkoutAt(
            EntityManager em, UUID userId, UUID routineId, Exercise exercise, Instant startedAt, Instant endedAt) {
        Exercise managed = em.find(Exercise.class, exercise.getId());

        Workout workout = Workout.create(
                userId,
                routineId,
                startedAt,
                endedAt,
                3600,
                List.of(new WorkoutExercisePlan(managed, List.of(
                        new WorkoutSetPlan(new BigDecimal("60.00"), 10, 45, 90),
                        new WorkoutSetPlan(new BigDecimal("60.00"), 8, 40, 0)))));
        em.persist(workout);

        em.flush();
        em.clear();
        return workout;
    }
}
