package com.fitset.core.user.domain;

import com.fitset.global.common.BaseEntity;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "body_weight_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BodyWeightHistory extends BaseEntity {

    private static final BigDecimal MIN_WEIGHT = BigDecimal.valueOf(20);
    private static final BigDecimal MAX_WEIGHT = BigDecimal.valueOf(300);
    private static final Duration CLOCK_SKEW_TOLERANCE = Duration.ofMinutes(5);

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "weight", nullable = false, precision = 5, scale = 2)
    private BigDecimal weight;

    @Column(name = "measured_at", nullable = false)
    private Instant measuredAt;

    public static BodyWeightHistory measuredNow(UUID userId, BigDecimal weight, Instant now) {
        return new BodyWeightHistory(userId, weight, now, now);
    }

    public BodyWeightHistory(UUID userId, BigDecimal weight, Instant measuredAt, Instant now) {
        verifyWeight(weight);
        verifyMeasuredAt(measuredAt, now);
        this.userId = userId;
        this.weight = weight;
        this.measuredAt = measuredAt;
    }

    private static void verifyWeight(BigDecimal weight) {
        if (weight.compareTo(MIN_WEIGHT) < 0 || weight.compareTo(MAX_WEIGHT) > 0) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    private static void verifyMeasuredAt(Instant measuredAt, Instant now) {
        if (measuredAt.isAfter(now.plus(CLOCK_SKEW_TOLERANCE))) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    public void verifyOwner(UUID userId) {
        if (!this.userId.equals(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.BODY_WEIGHT_LOG_FORBIDDEN);
        }
    }
}
