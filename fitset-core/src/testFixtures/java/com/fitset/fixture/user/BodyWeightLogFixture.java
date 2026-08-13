package com.fitset.fixture.user;

import com.fitset.user.bodyweight.BodyWeightLog;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class BodyWeightLogFixture {

    private BodyWeightLogFixture() {}

    public static BodyWeightLog log(UUID userId, String weightKg, String measuredAt) {
        return BodyWeightLog.create(userId, new BigDecimal(weightKg), Instant.parse(measuredAt));
    }
}
