package com.fitset.user.bodyweight.domain;

import static java.util.Objects.requireNonNull;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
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

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "weight", nullable = false, precision = 5, scale = 2)
    private BigDecimal weight;

    @Column(name = "measured_at", nullable = false)
    private Instant measuredAt;

    private BodyWeightHistory(UUID userId, BigDecimal weight, Instant measuredAt) {
        this.userId = requireNonNull(userId);
        this.weight = requireNonNull(weight);
        this.measuredAt = requireNonNull(measuredAt);
    }

    public static BodyWeightHistory create(UUID userId, BigDecimal weight, Instant measuredAt) {
        return new BodyWeightHistory(userId, weight, measuredAt);
    }

    public void verifyOwner(UUID userId) {
        if (!this.userId.equals(userId)) {
            throw new BusinessException(ErrorCode.BODY_WEIGHT_LOG_FORBIDDEN);
        }
    }
}
