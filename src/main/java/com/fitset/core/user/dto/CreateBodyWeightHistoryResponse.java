package com.fitset.core.user.dto;

import com.fitset.core.user.domain.BodyWeightHistory;
import java.util.UUID;

public record CreateBodyWeightHistoryResponse(
        UUID bodyWeightHistoryId
) {

    public static CreateBodyWeightHistoryResponse from(BodyWeightHistory history) {
        return new CreateBodyWeightHistoryResponse(history.getId());
    }
}
