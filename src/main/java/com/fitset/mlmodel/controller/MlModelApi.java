package com.fitset.mlmodel.controller;

import com.fitset.mlmodel.domain.Platform;
import com.fitset.mlmodel.dto.LatestModelsResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;

@Tag(name = "운동 인식 모델", description = "앱이 내려받을 운동 인식 모델 조회 API")
public interface MlModelApi {

    @Operation(summary = "최신 모델 조회", description = "종목 분류 모델과 종목별 랩카운팅 모델의 최신 버전과 내려받을 URL 을 조회한다. 모델 URL 과 랩카운팅 metaUrl 은 1시간 뒤 만료되는 presigned URL 이다. isUpToDate 는 보낸 버전이 최신 버전과 같은지이고, 보내지 않은 종목은 false 다.")
    LatestModelsResponse getLatestModels(
            UUID loginUserId,
            @Parameter(description = "플랫폼", required = true) Platform platform,
            @Parameter(description = "앱에 있는 분류 모델 버전", example = "v1.2") String classifierVersion,
            @Parameter(description = "앱에 있는 랩카운팅 모델 버전. 종목:버전 을 쉼표로 잇는다", example = "PUSHUP:v1.0,SQUAT:v1.0") List<String> phaseVersions
    );
}
