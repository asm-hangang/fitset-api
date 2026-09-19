package com.fitset.fixture.workouttemplate;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workouttemplate.domain.NewWorkoutTemplate;
import com.fitset.workouttemplate.domain.NewWorkoutTemplate.NewWorkoutExerciseTemplate;
import com.fitset.workouttemplate.domain.NewWorkoutTemplate.NewWorkoutSetTemplate;
import com.fitset.workouttemplate.domain.WorkoutExerciseSetTemplate;
import com.fitset.workouttemplate.domain.WorkoutExerciseTemplate;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class WorkoutTemplateFixture {

    public static final String CHEST_TEMPLATE_NAME = "가슴·삼두 루틴 A";

    private static final Instant UPDATED_AT = Instant.parse("2026-07-03T09:00:00Z");

    private WorkoutTemplateFixture() {}

    public static WorkoutTemplate workoutTemplateNamed(UUID userId, String name) {
        return new WorkoutTemplate(UUID.randomUUID(), userId, name, false, UPDATED_AT,
                List.of(new WorkoutExerciseTemplate(UUID.randomUUID(), UUID.randomUUID(), List.of(
                        new WorkoutExerciseSetTemplate(UUID.randomUUID(), new BigDecimal("60.00"), 10, 0)))));
    }

    public static NewWorkoutTemplate chestNewWorkoutTemplate(UUID userId, Exercise exercise) {
        return newWorkoutTemplate(userId, CHEST_TEMPLATE_NAME, exercise.getId());
    }

    public static NewWorkoutTemplate newWorkoutTemplate(UUID userId, String name, UUID exerciseId) {
        return new NewWorkoutTemplate(userId, name, false,
                List.of(new NewWorkoutExerciseTemplate(exerciseId, List.of(
                        new NewWorkoutSetTemplate(new BigDecimal("60.00"), 10, 0),
                        new NewWorkoutSetTemplate(new BigDecimal("60.00"), 8, 0)))));
    }
}
