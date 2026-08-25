package com.fitset.fixture.workouttemplate;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import com.fitset.workouttemplate.domain.WorkoutExerciseTemplate;
import com.fitset.workouttemplate.dto.WorkoutTemplateCommitRequest.InnerExerciseRequest;
import com.fitset.workouttemplate.dto.WorkoutTemplateCommitRequest.InnerSetRequest;
import com.fitset.workouttemplate.dto.WorkoutTemplateCommitRequest;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class WorkoutTemplateFixture {

    private WorkoutTemplateFixture() {}

    public static WorkoutTemplate chestTemplate(UUID userId, Exercise exercise) {
        return workoutTemplate(userId, "가슴·삼두 루틴 A", exercise.getId(), 2);
    }

    public static WorkoutTemplate workoutTemplateNamed(UUID userId, String name) {
        return workoutTemplate(userId, name, UUID.randomUUID(), 1);
    }

    public static WorkoutTemplate workoutTemplateNamed(UUID userId, Exercise exercise, String name) {
        return workoutTemplate(userId, name, exercise.getId(), 1);
    }

    private static WorkoutTemplate workoutTemplate(UUID userId, String name, UUID exerciseId, int setCount) {
        WorkoutTemplate workoutTemplate = WorkoutTemplate.create(userId, name, false);
        WorkoutExerciseTemplate exercise = workoutTemplate.addExercise(exerciseId);
        for (int i = 0; i < setCount; i++) {
            exercise.addSet(new BigDecimal("60.00"), 10, 0);
        }
        return workoutTemplate;
    }

    public static WorkoutTemplateCommitRequest chestTemplateRequest(UUID exerciseId) {
        return new WorkoutTemplateCommitRequest("가슴·삼두 루틴 A", false, List.of(
                new InnerExerciseRequest(exerciseId, List.of(
                        new InnerSetRequest(new BigDecimal("60.00"), 10, null),
                        new InnerSetRequest(new BigDecimal("60.00"), 10, null)))));
    }
}
