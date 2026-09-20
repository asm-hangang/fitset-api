package com.fitset.user.domain;

import com.fitset._common.exception.BusinessException;
import com.fitset._common.exception.ErrorCode;
import com.fitset._common.domain.BaseEntity;
import jakarta.persistence.AttributeOverride;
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
@AttributeOverride(name = "id", column = @Column(name = "body_weight_history_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BodyWeightHistory extends BaseEntity {

    @Column(name = "social_user_id", nullable = false)
    private UUID userId;

    @Column(name = "weight", nullable = false, precision = 5, scale = 2)
    private BigDecimal weight;

    @Column(name = "measured_at", nullable = false)
    private Instant measuredAt;

    public BodyWeightHistory(UUID userId, BigDecimal weight, Instant measuredAt) {
        this.userId = userId;
        this.weight = weight;
        this.measuredAt = measuredAt;
    }

    public void verifyOwner(UUID userId) {
        if (!this.userId.equals(userId)) {
            throw new BusinessException(ErrorCode.BODY_WEIGHT_LOG_FORBIDDEN);
        }
    }
}
