package com.fitset.fixture.training;

import com.fitset.core.training.domain.Routine;
import com.fitset.core.training.domain.RoutineExercise;
import com.fitset.core.training.dto.CreateRoutineRequest;
import com.fitset.core.training.dto.RoutineExerciseRequest;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.test.util.ReflectionTestUtils;

public final class RoutineFixture {

    public static final String CHEST_TEMPLATE_NAME = "가슴·삼두 루틴 A";

    private RoutineFixture() {}

    public static Routine routine(UUID userId, String name) {
        return routineWithExercises(userId, name, List.of(UUID.randomUUID()));
    }

    public static Routine routineWithExercises(UUID userId, String name, List<UUID> ids) {
        var sets = List.of(new RoutineExercise.SetSpec(BigDecimal.TEN, 10, 0));
        return new Routine(
                userId,
                UUID.randomUUID(),
                name,
                false,
                ids.stream().map(id -> new RoutineExercise.Spec(id, sets)).toList());
    }

    public static CreateRoutineRequest chestTemplateRequest(UUID exerciseId) {
        return templateRequest(CHEST_TEMPLATE_NAME, exerciseId);
    }

    public static CreateRoutineRequest templateRequest(String name, UUID exerciseId) {
        return new CreateRoutineRequest(
                UUID.randomUUID(),
                name,
                false,
                List.of(new RoutineExerciseRequest(
                        exerciseId,
                        List.of(
                                new RoutineExerciseRequest.SetRequest(new BigDecimal("60.00"), 10, 0),
                                new RoutineExerciseRequest.SetRequest(new BigDecimal("60.00"), 8, 0)))));
    }

    public static Routine chestTemplateEntity(UUID userId, UUID exerciseId) {
        return templateEntity(userId, exerciseId, CHEST_TEMPLATE_NAME);
    }

    public static Routine templateEntity(UUID userId, UUID exerciseId, String name) {
        return templateRequest(name, exerciseId).toRoutine(userId);
    }

    /** 저장된 것처럼 id 가 심긴 가슴 루틴. */
    public static Routine chestTemplate(UUID userId, UUID routineId, UUID exerciseId) {
        Routine routine = chestTemplateRequest(exerciseId).toRoutine(userId);
        ReflectionTestUtils.setField(routine, "id", routineId);

        return routine;
    }
}
