package com.fitset.fixture.workouttemplate;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workouttemplate.domain.NewWorkoutTemplate;
import com.fitset.workouttemplate.domain.NewWorkoutTemplate.NewWorkoutExerciseTemplate;
import com.fitset.workouttemplate.domain.NewWorkoutTemplate.NewWorkoutSetTemplate;
import com.fitset.workouttemplate.domain.WorkoutExerciseSetTemplate;
import com.fitset.workouttemplate.domain.WorkoutExerciseTemplate;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import com.fitset.workouttemplate.entity.WorkoutExerciseSetTemplateEntity;
import com.fitset.workouttemplate.entity.WorkoutExerciseTemplateEntity;
import com.fitset.workouttemplate.entity.WorkoutTemplateEntity;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class WorkoutTemplatePersister {

    private WorkoutTemplatePersister() {}

    public static WorkoutTemplate persistChestTemplate(EntityManager em, UUID userId, Exercise exercise) {
        return persistTemplateNamed(em, userId, exercise, WorkoutTemplateFixture.CHEST_TEMPLATE_NAME);
    }

    // 도메인 애그리거트를 엔티티로 내려 심는다. 매니저가 하는 일을 픽스처가 그대로 따라 한다.
    public static WorkoutTemplate persistTemplateNamed(
            EntityManager em,
            UUID userId,
            Exercise exercise,
            String name
    ) {
        NewWorkoutTemplate newWorkoutTemplate =
                WorkoutTemplateFixture.newWorkoutTemplate(userId, name, exercise.getId());

        WorkoutTemplateEntity entity = new WorkoutTemplateEntity(
                newWorkoutTemplate.userId(), newWorkoutTemplate.name(), newWorkoutTemplate.aiGenerated());
        em.persist(entity);
        List<WorkoutExerciseTemplate> exercises = new ArrayList<>();
        for (NewWorkoutExerciseTemplate newExercise : newWorkoutTemplate.exercises()) {
            WorkoutExerciseTemplateEntity exerciseEntity = new WorkoutExerciseTemplateEntity(
                    entity.getId(), newExercise.exerciseId(), exercises.size());
            em.persist(exerciseEntity);
            List<WorkoutExerciseSetTemplate> sets = new ArrayList<>();
            for (NewWorkoutSetTemplate newSet : newExercise.sets()) {
                WorkoutExerciseSetTemplateEntity setEntity = new WorkoutExerciseSetTemplateEntity(
                        exerciseEntity.getId(), sets.size(),
                        newSet.defaultWeight(), newSet.targetReps(), newSet.targetDuration());
                em.persist(setEntity);
                sets.add(new WorkoutExerciseSetTemplate(setEntity.getId(), setEntity.getDefaultWeight(),
                        setEntity.getTargetReps(), setEntity.getTargetDuration()));
            }
            exercises.add(new WorkoutExerciseTemplate(exerciseEntity.getId(), newExercise.exerciseId(), sets));
        }

        em.flush();
        em.clear();
        return new WorkoutTemplate(entity.getId(), userId, name, false, entity.getUpdatedAt(), exercises);
    }
}
