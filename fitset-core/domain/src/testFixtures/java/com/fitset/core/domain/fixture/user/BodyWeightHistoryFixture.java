package com.fitset.core.domain.fixture.user;

import com.fitset.core.domain.user.BodyWeightHistory;
import com.fitset.core.domain.user.BodyWeightHistory;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class BodyWeightHistoryFixture {

    public static final Instant MEASURED_AT = Instant.parse("2026-07-25T07:30:00Z");

    private BodyWeightHistoryFixture() {}

    public static BodyWeightHistory bodyWeightHistory(UUID userId, String weight, String measuredAt) {
        return new BodyWeightHistory(userId, new BigDecimal(weight), Instant.parse(measuredAt));
    }
}
