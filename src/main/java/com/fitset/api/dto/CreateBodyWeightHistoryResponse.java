package com.fitset.api.dto;

import com.fitset.domain.user.body.BodyWeightHistory;
import java.util.UUID;

public record CreateBodyWeightHistoryResponse(
        UUID bodyWeightHistoryId
) {

    public static CreateBodyWeightHistoryResponse from(BodyWeightHistory history) {
        return new CreateBodyWeightHistoryResponse(history.getId());
    }
}
