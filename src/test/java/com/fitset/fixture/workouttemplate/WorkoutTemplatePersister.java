package com.fitset.fixture.workouttemplate;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class WorkoutTemplatePersister {

    private WorkoutTemplatePersister() {}

    public static WorkoutTemplate persistChestTemplate(EntityManager em, UUID userId, Exercise exercise) {
        return persist(em, WorkoutTemplateFixture.chestTemplate(userId, exercise));
    }

    public static WorkoutTemplate persistTemplateNamed(EntityManager em, UUID userId, Exercise exercise, String name) {
        return persist(em, WorkoutTemplateFixture.workoutTemplateNamed(userId, exercise, name));
    }

    private static WorkoutTemplate persist(EntityManager em, WorkoutTemplate workoutTemplate) {
        em.persist(workoutTemplate);

        em.flush();
        em.clear();
        return workoutTemplate;
    }
}
