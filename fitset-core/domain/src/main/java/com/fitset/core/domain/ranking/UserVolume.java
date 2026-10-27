package com.fitset.core.domain.ranking;

import java.math.BigDecimal;
import java.util.UUID;

public record UserVolume(
        UUID userId,
        BigDecimal volume
) {
}
