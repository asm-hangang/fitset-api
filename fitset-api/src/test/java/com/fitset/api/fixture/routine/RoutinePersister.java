package com.fitset.api.fixture.routine;

import com.fitset.api.routine.usecase.mapper.CreateRoutineMapper;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.routine.Routine;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class RoutinePersister {

    private RoutinePersister() {}

    public static UUID persistChestTemplate(EntityManager em, UUID userId, Exercise exercise) {
        return persistTemplateNamed(em, userId, exercise, RoutineFixture.CHEST_TEMPLATE_NAME);
    }

    public static UUID persistTemplateNamed(
            EntityManager em,
            UUID userId,
            Exercise exercise,
            String name
    ) {
        Routine routine =
                CreateRoutineMapper.toRoutine(RoutineFixture.templateRequest(name, exercise.getId()).toInput(userId));
        em.persist(routine);
        em.flush();
        em.clear();

        return routine.getId();
    }

    public static void deleteTemplate(EntityManager em, UUID routineId) {
        em.find(Routine.class, routineId).delete();
        em.flush();
        em.clear();
    }
}
