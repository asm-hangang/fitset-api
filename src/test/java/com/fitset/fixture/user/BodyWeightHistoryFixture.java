package com.fitset.fixture.user;

import com.fitset.user.bodyweight.domain.BodyWeightHistory;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class BodyWeightHistoryFixture {

    private BodyWeightHistoryFixture() {}

    public static BodyWeightHistory log(UUID userId, String weightKg, String measuredAt) {
        return BodyWeightHistory.create(userId, new BigDecimal(weightKg), Instant.parse(measuredAt));
    }
}
