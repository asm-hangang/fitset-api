package com.fitset.api.dto;

import com.fitset.domain.user.body.BodyWeightHistory;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BodyWeightHistoryListResponse(
        List<BodyWeightHistoryResponse> items
) {

    public record BodyWeightHistoryResponse(
            UUID id,
            BigDecimal weight,
            Instant measuredAt
    ) {
    }

    public static BodyWeightHistoryListResponse from(List<BodyWeightHistory> histories) {
        return new BodyWeightHistoryListResponse(histories.stream()
                .map(history -> new BodyWeightHistoryResponse(
                        history.getId(), history.getWeight(), history.getMeasuredAt()))
                .toList());
    }
}
