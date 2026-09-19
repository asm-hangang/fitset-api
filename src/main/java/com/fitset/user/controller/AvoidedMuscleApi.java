package com.fitset.user.controller;

import com.fitset.common.dto.ListApiResponse;
import com.fitset.user.dto.AvoidedMuscleResponse;
import com.fitset.user.dto.UpdateAvoidedMusclesRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;

@Tag(name = UserProfileApi.TAG)
public interface AvoidedMuscleApi {

    @Operation(summary = "기피 근육 조회", description = "사용자가 설정한 기피 근육 목록을 반환한다.")
    ListApiResponse<AvoidedMuscleResponse> getAvoidedMuscles(UUID loginUserId);

    @Operation(
            summary = "기피 근육 설정",
            description = "기피 근육 집합을 전체 교체한다(빈 배열=전체 해제). 본문 없이 204 로 답한다.")
    void updateAvoidedMuscles(UUID loginUserId, UpdateAvoidedMusclesRequest request);
}
