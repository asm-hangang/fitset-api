package com.fitset.routine.controller;

import com.fitset.auth.web.LoginUser;
import com.fitset.common.response.ApiResponse;
import com.fitset.common.response.ListResponse;
import com.fitset.routine.dto.RoutineCommitRequest;
import com.fitset.routine.dto.RoutineDetailResponse;
import com.fitset.routine.dto.RoutineSummaryResponse;
import com.fitset.routine.service.RoutineCommandService;
import com.fitset.routine.service.RoutineQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "루틴", description = "운동 루틴(템플릿) 조회·편집 API")
@RestController
@RequestMapping("/routines")
@RequiredArgsConstructor
public class RoutineController {

    private final RoutineQueryService routineQueryService;
    private final RoutineCommandService routineCommandService;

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

    @Operation(summary = "루틴 커밋", description = "이름·종목·세트 스냅샷으로 루틴을 신규 생성한다.")
    @PostMapping(version = "1")
    public ResponseEntity<ApiResponse<RoutineDetailResponse>> createRoutine(
            @LoginUser UUID loginUserId, @Valid @RequestBody RoutineCommitRequest request) {
        RoutineDetailResponse data = routineCommandService.createRoutine(loginUserId, request);
        return ResponseEntity.created(URI.create("/api/v1/routines/" + data.id())).body(ApiResponse.ok(data));
    }

    @Operation(summary = "루틴 전체 수정", description = "루틴 스냅샷을 통째로 교체한다(하위 트리 전량 삭제 후 재삽입). 본인 소유만.")
    @PutMapping(path = "/{routineId}", version = "1")
    public ResponseEntity<ApiResponse<RoutineDetailResponse>> replaceRoutine(
            @LoginUser UUID loginUserId,
            @Parameter(description = "루틴 ID", required = true) @PathVariable UUID routineId,
            @Valid @RequestBody RoutineCommitRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(routineCommandService.replaceRoutine(loginUserId, routineId, request)));
    }

    @Operation(summary = "루틴 삭제", description = "루틴과 하위 종목·세트를 삭제한다. 본인 소유만.")
    @DeleteMapping(path = "/{routineId}", version = "1")
    public ResponseEntity<Void> deleteRoutine(
            @LoginUser UUID loginUserId,
            @Parameter(description = "루틴 ID", required = true) @PathVariable UUID routineId) {
        routineCommandService.deleteRoutine(loginUserId, routineId);
        return ResponseEntity.noContent().build();
    }
}
