package com.fitset.fixture.workouttemplate;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class WorkoutTemplatePersister {

    private WorkoutTemplatePersister() {}

    public static WorkoutTemplate persistChestTemplate(EntityManager em, UUID userId, Exercise exercise) {
        WorkoutTemplate workoutTemplate = WorkoutTemplateFixture.chestTemplate(userId, exercise);
        em.persist(workoutTemplate);

        em.flush();
        em.clear();
        return workoutTemplate;
    }
}
