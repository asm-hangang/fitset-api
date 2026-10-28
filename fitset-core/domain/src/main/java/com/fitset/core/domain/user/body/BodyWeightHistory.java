package com.fitset.core.domain.user.body;

import com.fitset.core.domain.common.BaseEntity;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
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

    public BodyWeightHistory(UUID userId, BigDecimal weight, Instant measuredAt) {
        if (weight.signum() <= 0) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        this.userId = userId;
        this.weight = weight;
        this.measuredAt = measuredAt;
    }

    public void verifyOwner(UUID userId) {
        if (!this.userId.equals(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.BODY_WEIGHT_LOG_FORBIDDEN);
        }
    }
}
