package com.fitset.user.domain;

import com.fitset.common.domain.BaseTimeEntity;
import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "body_weight_log")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BodyWeightLog extends BaseTimeEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "weight_kg", nullable = false, precision = 5, scale = 2)
    private BigDecimal weightKg;

    @Column(name = "measured_at", nullable = false)
    private Instant measuredAt;

    private BodyWeightLog(UUID userId, BigDecimal weightKg, Instant measuredAt) {
        this.userId = userId;
        this.weightKg = weightKg;
        this.measuredAt = measuredAt;
    }

    public static BodyWeightLog create(UUID userId, BigDecimal weightKg, Instant measuredAt) {
        if (userId == null || weightKg == null || measuredAt == null
                || weightKg.compareTo(BigDecimal.ZERO) <= 0) {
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
