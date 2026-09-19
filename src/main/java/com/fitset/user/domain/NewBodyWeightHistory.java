package com.fitset.user.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record NewBodyWeightHistory(
        UUID userId,
        BigDecimal weight,
        Instant measuredAt
) {
}
