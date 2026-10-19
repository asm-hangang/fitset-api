package com.fitset.fixture.workouttemplate;

import com.fitset.workouttemplate.dto.CreateWorkoutTemplateRequest;
import com.fitset.workouttemplate.dto.CreateWorkoutTemplateRequest.InnerExerciseRequest;
import com.fitset.workouttemplate.dto.CreateWorkoutTemplateRequest.InnerSetRequest;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class WorkoutTemplateFixture {

    public static final String CHEST_TEMPLATE_NAME = "가슴·삼두 루틴 A";

    private WorkoutTemplateFixture() {}

    public static CreateWorkoutTemplateRequest chestTemplateRequest(UUID exerciseId) {
        return templateRequest(CHEST_TEMPLATE_NAME, exerciseId);
    }

    public static CreateWorkoutTemplateRequest templateRequest(String name, UUID exerciseId) {
        return new CreateWorkoutTemplateRequest(UUID.randomUUID(), name, false,
                List.of(new InnerExerciseRequest(exerciseId, List.of(
                        new InnerSetRequest(new BigDecimal("60.00"), 10, 0),
                        new InnerSetRequest(new BigDecimal("60.00"), 8, 0)))));
    }
}
