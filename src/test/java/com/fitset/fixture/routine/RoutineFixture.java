package com.fitset.fixture.routine;

import com.fitset.routine.controller.dto.CreateRoutineRequest;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.usecase.input.ExerciseInput;
import com.fitset.routine.usecase.input.SetInput;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.test.util.ReflectionTestUtils;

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

    /** 저장된 것처럼 id 가 심긴 가슴 루틴. */
    public static Routine chestTemplate(UUID userId, UUID routineId, UUID exerciseId) {
        Routine routine = chestTemplateRequest(exerciseId).toInput(userId).toRoutine();
        ReflectionTestUtils.setField(routine, "id", routineId);

        return routine;
    }
}
