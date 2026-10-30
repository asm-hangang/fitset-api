package com.fitset.api.routine.dto;

import com.fitset.core.domain.routine.Routine;
import java.util.UUID;

public record CreateRoutineResponse(
        UUID routineId
) {

    public static CreateRoutineResponse from(Routine routine) {
        return new CreateRoutineResponse(routine.getId());
    }
}
