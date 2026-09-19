package com.fitset.fixture.user;

import com.fitset.user.domain.BodyWeightHistory;
import com.fitset.user.domain.NewBodyWeightHistory;
import com.fitset.user.entity.BodyWeightHistoryEntity;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class BodyWeightHistoryFixture {

    public static final Instant MEASURED_AT = Instant.parse("2026-07-25T07:30:00Z");

    private BodyWeightHistoryFixture() {}

    public static BodyWeightHistory bodyWeightHistory(UUID userId, String weight) {
        return new BodyWeightHistory(UUID.randomUUID(), userId, new BigDecimal(weight), MEASURED_AT);
    }

    public static NewBodyWeightHistory newBodyWeightHistory(UUID userId, String weight) {
        return new NewBodyWeightHistory(userId, new BigDecimal(weight), MEASURED_AT);
    }

    public static BodyWeightHistoryEntity bodyWeightHistoryEntity(UUID userId, String weight, String measuredAt) {
        return new BodyWeightHistoryEntity(userId, new BigDecimal(weight), Instant.parse(measuredAt));
    }
}
