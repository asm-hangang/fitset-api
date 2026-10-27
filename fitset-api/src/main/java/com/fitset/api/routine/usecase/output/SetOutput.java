package com.fitset.api.routine.usecase.output;

import com.fitset.core.domain.routine.RoutineSet;
import java.math.BigDecimal;
import java.util.UUID;

public record SetOutput(
        UUID id,
        int sortOrder,
        BigDecimal defaultWeight,
        int targetReps,
        int targetDuration
) {

    public static SetOutput of(RoutineSet set) {
        return new SetOutput(set.getId(), set.getSortOrder(), set.getDefaultWeight(),
                set.getTargetReps(), set.getTargetDuration());
    }
}
