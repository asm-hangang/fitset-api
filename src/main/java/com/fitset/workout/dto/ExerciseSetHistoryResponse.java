package com.fitset.workout.dto;

import com.fitset.workout.domain.ExerciseSetHistory;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ExerciseSetHistoryResponse(
        UUID id,
        Instant createdAt,
        int orderIndex,
        BigDecimal weight,
        Integer reps,
        Integer duration,
        int rest,
        boolean personalRecord
) {

    public static ExerciseSetHistoryResponse of(ExerciseSetHistory history, boolean personalRecord) {
        return new ExerciseSetHistoryResponse(history.id(), history.createdAt(), history.orderIndex(),
                history.weight(), history.reps(), history.duration(), history.rest(), personalRecord);
    }
}
