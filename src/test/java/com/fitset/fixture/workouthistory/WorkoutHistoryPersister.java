package com.fitset.fixture.workouthistory;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workouthistory.domain.WorkoutHistory;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.UUID;

public final class WorkoutHistoryPersister {

    private WorkoutHistoryPersister() {}

    public static WorkoutHistory persistBenchHistory(EntityManager em, UUID userId, Exercise exercise) {
        return persistBenchHistory(em, userId, null, exercise);
    }

    public static WorkoutHistory persistBenchHistory(
            EntityManager em,
            UUID userId,
            UUID workoutTemplateId,
            Exercise exercise
    ) {
        return persistBenchHistoryAt(
                em, userId, workoutTemplateId, exercise, WorkoutHistoryFixture.STARTED_AT, WorkoutHistoryFixture.ENDED_AT);
    }

    public static WorkoutHistory persistBenchHistoryAt(
            EntityManager em,
            UUID userId,
            UUID workoutTemplateId,
            Exercise exercise,
            Instant startedAt,
            Instant endedAt
    ) {
        WorkoutHistory workoutHistory = WorkoutHistoryFixture.benchHistory(userId, workoutTemplateId, exercise, startedAt, endedAt);
        em.persist(workoutHistory);

        em.flush();
        em.clear();
        return workoutHistory;
    }
}
