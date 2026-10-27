package com.fitset.api.user.usecase.output;

import com.fitset.core.domain.user.BodyWeightHistory;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BodyWeightHistoryOutput(
        UUID id,
        BigDecimal weight,
        Instant measuredAt
) {

    public static BodyWeightHistoryOutput of(BodyWeightHistory history) {
        return new BodyWeightHistoryOutput(history.getId(), history.getWeight(), history.getMeasuredAt());
    }
}
