package com.fitset.core.training.dto;

import com.fitset.core.training.domain.Routine;
import java.util.UUID;

public record CreateRoutineResponse(
        UUID routineId
) {

    public static CreateRoutineResponse from(Routine routine) {
        return new CreateRoutineResponse(routine.getId());
    }
}
