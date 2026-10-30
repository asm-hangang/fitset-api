package com.fitset.api.user.body.dto;

import com.fitset.core.domain.user.body.BodyWeightHistory;
import java.util.UUID;

public record CreateBodyWeightHistoryResponse(
        UUID bodyWeightHistoryId
) {

    public static CreateBodyWeightHistoryResponse from(BodyWeightHistory history) {
        return new CreateBodyWeightHistoryResponse(history.getId());
    }
}
