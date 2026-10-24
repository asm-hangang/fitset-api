package com.fitset.fixture.routine;

import com.fitset.routine.controller.CreateRoutineRequest;
import com.fitset.routine.usecase.CreateRoutineUseCase.ExerciseInput;
import com.fitset.routine.usecase.CreateRoutineUseCase.SetInput;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class RoutineFixture {

    public static final String CHEST_TEMPLATE_NAME = "가슴·삼두 루틴 A";

    private RoutineFixture() {}

    public static CreateRoutineRequest chestTemplateRequest(UUID exerciseId) {
        return templateRequest(CHEST_TEMPLATE_NAME, exerciseId);
    }

    public static CreateRoutineRequest templateRequest(String name, UUID exerciseId) {
        return new CreateRoutineRequest(UUID.randomUUID(), name, false,
                List.of(new ExerciseInput(exerciseId, List.of(
                        new SetInput(new BigDecimal("60.00"), 10, 0),
                        new SetInput(new BigDecimal("60.00"), 8, 0)))));
    }
}
