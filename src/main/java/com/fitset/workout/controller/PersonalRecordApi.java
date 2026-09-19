package com.fitset.workout.controller;

import com.fitset.common.dto.ApiResponse;
import com.fitset.workout.dto.PersonalRecordResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;

@Tag(name = "개인 최고 기록", description = "종목별 개인 최고 기록 조회 API")
public interface PersonalRecordApi {

    @Operation(
            summary = "종목별 개인 최고 기록 조회",
            description = """
                    그 종목에서 본인이 세운 최고 기록을 조회한다.
                    중량 종목은 추정 1RM, 맨몸 종목은 횟수, 시간 종목은 지속 시간이 기준이다.
                    아직 기록이 없으면 data 가 null 이다.""")
    ApiResponse<PersonalRecordResponse> getPersonalRecord(
            UUID loginUserId,
            @Parameter(description = "종목 ID", required = true) UUID exerciseId
    );
}
