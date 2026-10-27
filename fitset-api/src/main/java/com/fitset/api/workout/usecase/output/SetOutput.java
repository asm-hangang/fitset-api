package com.fitset.api.workout.usecase.output;

import com.fitset.core.domain.workout.WorkoutExerciseSet;
import java.math.BigDecimal;
import java.util.UUID;

public record SetOutput(
        UUID id,
        int sortOrder,
        BigDecimal weight,
        Integer reps,
        Integer duration,
        int rest,
        BigDecimal oneRepMax,
        boolean personalRecord
) {

    public static SetOutput of(WorkoutExerciseSet set, boolean personalRecord, boolean weightHidden) {
        return new SetOutput(set.getId(), set.getSortOrder(), weightHidden ? null : set.getWeight(),
                set.getReps(), set.getDuration(), set.getRest(), weightHidden ? null : set.getOneRepMax(),
                personalRecord);
    }
}
