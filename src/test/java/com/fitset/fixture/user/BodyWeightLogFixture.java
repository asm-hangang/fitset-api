package com.fitset.fixture.user;

import com.fitset.user.domain.BodyWeightLog;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class BodyWeightLogFixture {

    private BodyWeightLogFixture() {}

    public static BodyWeightLog persistLog(EntityManager em, UUID userId, String weightKg, String measuredAt) {
        BodyWeightLog log = BodyWeightLog.create(userId, new BigDecimal(weightKg), Instant.parse(measuredAt));
        em.persist(log);

        em.flush();
        em.clear();
        return log;
    }
}
