package com.fitset.fixture.routine;

import com.fitset.exercise.domain.Exercise;
import com.fitset.routine.domain.Routine;
import jakarta.persistence.EntityManager;
import java.util.UUID;

/** 루틴 도메인 영속화 전담. 픽스처가 만든 객체를 저장한다. */
public final class RoutinePersister {

    private RoutinePersister() {}

    public static Routine persistChestRoutine(EntityManager em, UUID userId, Exercise exercise) {
        Routine routine = RoutineFixture.chestRoutine(userId, exercise);
        em.persist(routine);

        em.flush();
        em.clear();
        return routine;
    }
}
