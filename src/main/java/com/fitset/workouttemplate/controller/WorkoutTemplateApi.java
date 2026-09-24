package com.fitset.workouttemplate.controller;

import com.fitset._common.dto.PaginationResponse;
import com.fitset.workouttemplate.dto.CreateWorkoutTemplateRequest;
import com.fitset.workouttemplate.dto.CreateWorkoutTemplateResponse;
import com.fitset.workouttemplate.dto.WorkoutTemplateDetailResponse;
import com.fitset.workouttemplate.dto.WorkoutTemplateSummaryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;

@Tag(name = "루틴", description = "운동 루틴(템플릿) 조회·편집 API")
public interface WorkoutTemplateApi {

    @Operation(
            summary = "루틴 목록 조회",
            description = "본인 소유 루틴을 최근 수정 순으로 조회한다. 항목마다 종목 수·세트 수, 담은 종목(순서대로 ID·이름)과 마지막으로 이 루틴으로 운동한 시각(없으면 null)을 준다. page 를 올려 가며 다음 페이지를 잇고, page.hasNext 가 false 면 끝이다.")
    PaginationResponse<WorkoutTemplateSummaryResponse> getWorkoutTemplates(
            UUID loginUserId,
            @Parameter(description = "0 부터 시작하는 페이지 번호") int page,
            @Parameter(description = "페이지당 개수 (1~100)") int limit
    );

    @Operation(summary = "루틴 상세 조회", description = "루틴 ID로 종목·세트 구성 전체를 조회한다. 본인 소유만.")
    WorkoutTemplateDetailResponse getWorkoutTemplate(
            UUID loginUserId,
            @Parameter(description = "루틴 ID", required = true) UUID workoutTemplateId
    );

    @Operation(summary = "루틴 생성", description = "이름·종목·세트 스냅샷으로 루틴을 만들고 만들어진 식별자를 돌려준다.")
    CreateWorkoutTemplateResponse createWorkoutTemplate(UUID loginUserId, CreateWorkoutTemplateRequest request);

    @Operation(
            summary = "루틴 전체 수정",
            description = "루틴 스냅샷을 통째로 교체한다(종목·세트 전량 삭제 후 재삽입). 본문 없이 204 로 답한다. 본인 소유만.")
    void updateWorkoutTemplate(
            UUID loginUserId,
            @Parameter(description = "루틴 ID", required = true) UUID workoutTemplateId,
            CreateWorkoutTemplateRequest request
    );

    @Operation(summary = "루틴 삭제", description = "루틴과 하위 종목·세트를 삭제한다. 본인 소유만.")
    void deleteWorkoutTemplate(
            UUID loginUserId,
            @Parameter(description = "루틴 ID", required = true) UUID workoutTemplateId
    );
}
