package com.fitset.core.domain.fixture.routine;

import com.fitset.core.domain.routine.Routine;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class RoutinePersister {

    private RoutinePersister() {}

    public static Routine persistRoutine(EntityManager em, UUID userId, String name) {
        Routine routine = new Routine(userId, UUID.randomUUID(), name, false);
        em.persist(routine);
        em.flush();
        em.clear();
        return routine;
    }

    public static void deleteRoutine(EntityManager em, UUID routineId) {
        em.find(Routine.class, routineId).delete();
        em.flush();
        em.clear();
    }
}
