package com.fitset.user.entity;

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
public class BodyWeightHistoryEntity extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "weight", nullable = false, precision = 5, scale = 2)
    private BigDecimal weight;

    @Column(name = "measured_at", nullable = false)
    private Instant measuredAt;

    public BodyWeightHistoryEntity(UUID userId, BigDecimal weight, Instant measuredAt) {
        this.userId = userId;
        this.weight = weight;
        this.measuredAt = measuredAt;
    }
}
