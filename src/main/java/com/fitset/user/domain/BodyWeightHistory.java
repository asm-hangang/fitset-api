package com.fitset.user.domain;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BodyWeightHistory(
        UUID id,
        UUID userId,
        BigDecimal weight,
        Instant measuredAt
) {

    public void verifyOwner(UUID userId) {
        if (!this.userId.equals(userId)) {
            throw new BusinessException(ErrorCode.BODY_WEIGHT_LOG_FORBIDDEN);
        }
    }
}
