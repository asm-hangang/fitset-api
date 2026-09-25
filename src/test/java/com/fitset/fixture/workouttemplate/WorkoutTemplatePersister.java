package com.fitset.fixture.workouttemplate;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class WorkoutTemplatePersister {

    private WorkoutTemplatePersister() {}

    public static UUID persistChestTemplate(EntityManager em, UUID userId, Exercise exercise) {
        return persistTemplateNamed(em, userId, exercise, WorkoutTemplateFixture.CHEST_TEMPLATE_NAME);
    }

    public static UUID persistTemplateNamed(
            EntityManager em,
            UUID userId,
            Exercise exercise,
            String name
    ) {
        WorkoutTemplate workoutTemplate =
                WorkoutTemplateFixture.templateRequest(name, exercise.getId()).toWorkoutTemplate(userId);
        em.persist(workoutTemplate);
        em.flush();
        em.clear();

        return workoutTemplate.getId();
    }

    public static void deleteTemplate(EntityManager em, UUID workoutTemplateId) {
        em.find(WorkoutTemplate.class, workoutTemplateId).delete();
        em.flush();
        em.clear();
    }
}
