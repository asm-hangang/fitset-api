package com.fitset.user.controller;

import com.fitset.common.dto.ListApiResponse;
import com.fitset.user.dto.BodyWeightHistoryResponse;
import com.fitset.user.dto.CreateBodyWeightHistoryRequest;
import com.fitset.user.dto.CreateBodyWeightHistoryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;

@Tag(name = UserProfileApi.TAG)
public interface BodyWeightHistoryApi {

    @Operation(summary = "체중 기록 생성", description = "체중 측정값을 기록하고 만들어진 식별자를 돌려준다.")
    CreateBodyWeightHistoryResponse createBodyWeightHistory(UUID loginUserId, CreateBodyWeightHistoryRequest request);

    @Operation(summary = "체중 기록 목록", description = "본인 체중 기록 전건을 측정일 최신순으로 조회한다.")
    ListApiResponse<BodyWeightHistoryResponse> getBodyWeightHistories(UUID loginUserId);

    @Operation(summary = "체중 기록 삭제", description = "체중 기록 1건을 삭제한다. 본인 소유만.")
    void deleteBodyWeightHistory(
            UUID loginUserId,
            @Parameter(description = "체중 기록 ID", required = true) UUID bodyWeightHistoryId
    );
}
