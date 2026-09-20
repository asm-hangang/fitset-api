package com.fitset.ranking.domain;

import java.math.BigDecimal;
import java.util.UUID;

public record UserVolume(
        UUID userId,
        BigDecimal volume
) {
}
