package com.fitset.workouttemplate;

import com.fitset._resolver.LoginUser;
import com.fitset.common.dto.PageApiResponse;
import com.fitset.workouttemplate.dto.WorkoutTemplateCommitRequest;
import com.fitset.workouttemplate.dto.WorkoutTemplateDetailResponse;
import com.fitset.workouttemplate.dto.WorkoutTemplateSummaryResponse;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "루틴", description = "운동 루틴(템플릿) 조회·편집 API")
@RestController
@RequestMapping("/routines")
@RequiredArgsConstructor
public class WorkoutTemplateController {

    private final WorkoutTemplateService workoutTemplateService;

    @Operation(
            summary = "루틴 목록 조회",
            description = "본인 소유 루틴을 최근 수정 순으로 조회한다. 응답의 page.lastCursor 를 cursor 로 넘겨 다음 페이지를 잇는다.")
    @GetMapping(version = "1")
    public ResponseEntity<PageApiResponse<WorkoutTemplateSummaryResponse>> getWorkoutTemplates(
            @LoginUser UUID loginUserId,
            @Parameter(description = "직전 응답의 page.lastCursor. 첫 페이지는 생략한다.")
            @RequestParam(required = false) String cursor,
            @Parameter(description = "페이지당 개수 (1~100)") @RequestParam(defaultValue = "20") int limit
    ) {
        return ResponseEntity.ok(PageApiResponse.of(workoutTemplateService.getWorkoutTemplates(loginUserId, cursor, limit)));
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
    @GetMapping(path = "/{workoutTemplateId}", version = "1")
    public ResponseEntity<WorkoutTemplateDetailResponse> getWorkoutTemplate(
            @LoginUser UUID loginUserId,
            @Parameter(description = "루틴 ID", required = true) @PathVariable UUID workoutTemplateId
    ) {
        return ResponseEntity.ok(workoutTemplateService.getWorkoutTemplate(loginUserId, workoutTemplateId));
    }

    @Operation(summary = "루틴 커밋", description = "이름·종목·세트 스냅샷으로 루틴을 신규 생성한다.")
    @PostMapping(version = "1")
    public ResponseEntity<WorkoutTemplateDetailResponse> createWorkoutTemplate(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody WorkoutTemplateCommitRequest request
    ) {
        WorkoutTemplateDetailResponse data = workoutTemplateService.createWorkoutTemplate(loginUserId, request);
        return ResponseEntity.created(URI.create("/api/v1/routines/" + data.id())).body(data);
    }

    @Operation(summary = "루틴 전체 수정", description = "루틴 스냅샷을 통째로 교체한다(하위 트리 전량 삭제 후 재삽입). 본인 소유만.")
    @PutMapping(path = "/{workoutTemplateId}", version = "1")
    public ResponseEntity<WorkoutTemplateDetailResponse> replaceWorkoutTemplate(
            @LoginUser UUID loginUserId,
            @Parameter(description = "루틴 ID", required = true) @PathVariable UUID workoutTemplateId,
            @Valid @RequestBody WorkoutTemplateCommitRequest request
    ) {
        return ResponseEntity.ok(workoutTemplateService.replaceWorkoutTemplate(loginUserId, workoutTemplateId, request));
    }

    @Operation(summary = "루틴 삭제", description = "루틴과 하위 종목·세트를 삭제한다. 본인 소유만.")
    @DeleteMapping(path = "/{workoutTemplateId}", version = "1")
    public ResponseEntity<Void> deleteWorkoutTemplate(
            @LoginUser UUID loginUserId,
            @Parameter(description = "루틴 ID", required = true) @PathVariable UUID workoutTemplateId
    ) {
        workoutTemplateService.deleteWorkoutTemplate(loginUserId, workoutTemplateId);
        return ResponseEntity.noContent().build();
    }
}
