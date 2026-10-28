package com.fitset.api.fixture.routine;

import com.fitset.api.routine.CreateRoutineUseCase;
import com.fitset.api.routine.controller.dto.CreateRoutineRequest;
import com.fitset.api.routine.mapper.CreateRoutineMapper;
import com.fitset.core.domain.routine.Routine;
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
                List.of(new CreateRoutineUseCase.Input.Exercise(exerciseId, List.of(
                        new CreateRoutineUseCase.Input.Exercise.Set(new BigDecimal("60.00"), 10, 0),
                        new CreateRoutineUseCase.Input.Exercise.Set(new BigDecimal("60.00"), 8, 0)))));
    }

    public static Routine chestTemplateEntity(UUID userId, UUID exerciseId) {
        return templateEntity(userId, exerciseId, CHEST_TEMPLATE_NAME);
    }

    public static Routine templateEntity(UUID userId, UUID exerciseId, String name) {
        return CreateRoutineMapper.toRoutine(templateRequest(name, exerciseId).toInput(userId));
    }

    /** 저장된 것처럼 id 가 심긴 가슴 루틴. */
    public static Routine chestTemplate(UUID userId, UUID routineId, UUID exerciseId) {
        Routine routine = CreateRoutineMapper.toRoutine(chestTemplateRequest(exerciseId).toInput(userId));
        ReflectionTestUtils.setField(routine, "id", routineId);

        return routine;
    }
}
