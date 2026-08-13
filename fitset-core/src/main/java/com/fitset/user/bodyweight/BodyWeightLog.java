package com.fitset.user.bodyweight;

import static java.util.Objects.requireNonNull;

import com.fitset.common.BaseEntity;
import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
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
@Table(name = "body_weight_log")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BodyWeightLog extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "weight_kg", nullable = false, precision = 5, scale = 2)
    private BigDecimal weightKg;

    @Column(name = "measured_at", nullable = false)
    private Instant measuredAt;

    private BodyWeightLog(UUID userId, BigDecimal weightKg, Instant measuredAt) {
        this.userId = requireNonNull(userId);
        this.weightKg = requireNonNull(weightKg);
        this.measuredAt = requireNonNull(measuredAt);
    }

    public static BodyWeightLog create(UUID userId, BigDecimal weightKg, Instant measuredAt) {
        // 0 이하 체중은 도메인 규칙이라 남긴다. 존재 여부는 생성자가 본다.
        if (requireNonNull(weightKg).compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        return new BodyWeightLog(userId, weightKg, measuredAt);
    }

    public void verifyOwner(UUID userId) {
        if (!this.userId.equals(userId)) {
            throw new BusinessException(ErrorCode.BODY_WEIGHT_LOG_FORBIDDEN);
        }
    }
}
