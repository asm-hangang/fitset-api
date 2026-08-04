package com.fitset.routine.controller;

import com.fitset.auth.web.LoginUser;
import com.fitset.common.response.ApiResponse;
import com.fitset.common.response.ListResponse;
import com.fitset.routine.dto.RoutineDetailResponse;
import com.fitset.routine.dto.RoutineSummaryResponse;
import com.fitset.routine.service.RoutineQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "루틴", description = "운동 루틴(템플릿) 조회 API")
@RestController
@RequestMapping("/routines")
@RequiredArgsConstructor
public class RoutineController {

    private final RoutineQueryService routineQueryService;

    @Operation(summary = "루틴 목록 조회", description = "본인 소유 루틴 전체를 최근 수정 순으로 조회한다.")
    @GetMapping(version = "1")
    public ResponseEntity<ApiResponse<ListResponse<RoutineSummaryResponse>>> getRoutines(
            @LoginUser UUID loginUserId) {
        return ResponseEntity.ok(ApiResponse.ok(routineQueryService.getRoutines(loginUserId)));
    }

    @Operation(
            summary = "루틴 상세 조회",
            description = "루틴 ID로 종목·세트 구성 전체를 조회한다. 본인 소유 루틴만 접근 가능하다.",
            responses = {
                @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공"),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "403", description = "타 사용자 루틴 (ROUTINE_FORBIDDEN)"),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "404", description = "존재하지 않는 루틴 (ROUTINE_NOT_FOUND)")
            })
    @GetMapping(path = "/{routineId}", version = "1")
    public ResponseEntity<ApiResponse<RoutineDetailResponse>> getRoutine(
            @LoginUser UUID loginUserId,
            @Parameter(description = "루틴 ID", required = true) @PathVariable UUID routineId) {
        return ResponseEntity.ok(ApiResponse.ok(routineQueryService.getRoutine(loginUserId, routineId)));
    }
}
