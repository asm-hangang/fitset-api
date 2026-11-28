package com.fitset.api.dto;

import com.fitset.domain.training.routine.Routine;
import java.util.UUID;

public record CreateRoutineResponse(
        UUID routineId
) {

    public static CreateRoutineResponse from(Routine routine) {
        return new CreateRoutineResponse(routine.getId());
    }
}
