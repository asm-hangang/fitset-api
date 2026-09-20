package com.fitset.recovery.controller;

import com.fitset._common.dto.ListApiResponse;
import com.fitset.recovery.dto.MuscleRecoveryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;

@Tag(name = "회복도", description = "부위별 근육 회복도 조회 API")
public interface MuscleRecoveryApi {

    @Operation(
            summary = "부위별 근육 회복도 조회",
            description = """
                    본인 운동 기록으로 지금 부위마다 얼마나 회복됐는지를 돌려준다. 자극이 없었던 부위까지 전 부위가 나오고, 회복도가 낮은 부위가 먼저 온다.
                    recoveryRate 는 0~100 이다. 운동에서 센 세트 수를 주 자극 1.0 · 보조 자극 0.5 로 나눠 갖고, 운동이 끝난 뒤 지난 시간만큼 부위별 반감기로 줄인 뒤,
                    숙련도별 감당 한계와 견줘 매긴다. 한계만큼 남아 있으면 0 이다.
                    readyAt 은 회복도가 90 에 닿는 시각이고, 이미 90 이상이면 null 이다.""")
    ListApiResponse<MuscleRecoveryResponse> getMuscleRecoveries(UUID loginUserId);
}
