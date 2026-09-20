package com.fitset.user.dto;

import com.fitset.user.domain.BodyWeightHistory;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BodyWeightHistoryResponse(
        UUID id,
        BigDecimal weight,
        Instant measuredAt
) {

    public static List<BodyWeightHistoryResponse> ofAll(List<BodyWeightHistory> histories) {
        return histories.stream()
                .map(history -> new BodyWeightHistoryResponse(
                        history.getId(), history.getWeight(), history.getMeasuredAt()))
                .toList();
    }
}
