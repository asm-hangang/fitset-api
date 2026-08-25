package com.fitset.workouthistory;

import com.fitset._resolver.LoginUser;
import com.fitset.common.dto.PageApiResponse;
import com.fitset.workouthistory.dto.WorkoutHistoryCommitRequest;
import com.fitset.workouthistory.dto.WorkoutHistoryDetailResponse;
import com.fitset.workouthistory.dto.WorkoutHistorySummaryResponse;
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

@Tag(name = "워크아웃", description = "운동 세션 기록 CRUD API")
@RestController
@RequestMapping("/workouts")
@RequiredArgsConstructor
public class WorkoutHistoryController {

    private final WorkoutHistoryService workoutHistoryService;

    @Operation(
            summary = "세션 이력 목록 조회",
            description = "본인 소유 워크아웃을 최신순으로 조회한다. 응답의 page.lastCursor 를 cursor 로 넘겨 다음 페이지를 잇는다.")
    @GetMapping(version = "1")
    public ResponseEntity<PageApiResponse<WorkoutHistorySummaryResponse>> getWorkoutHistories(
            @LoginUser UUID loginUserId,
            @Parameter(description = "직전 응답의 page.lastCursor. 첫 페이지는 생략한다.")
            @RequestParam(required = false) String cursor,
            @Parameter(description = "페이지당 개수 (1~100)") @RequestParam(defaultValue = "20") int limit
    ) {
        return ResponseEntity.ok(PageApiResponse.of(workoutHistoryService.getWorkoutHistories(loginUserId, cursor, limit)));
    }

    @Operation(summary = "세션 상세 조회", description = "워크아웃 ID로 종목·세트 구성 전체를 조회한다. 본인 소유만.")
    @GetMapping(path = "/{workoutHistoryId}", version = "1")
    public ResponseEntity<WorkoutHistoryDetailResponse> getWorkoutHistory(
            @LoginUser UUID loginUserId,
            @Parameter(description = "워크아웃 ID", required = true) @PathVariable UUID workoutHistoryId
    ) {
        return ResponseEntity.ok(workoutHistoryService.getWorkoutHistory(loginUserId, workoutHistoryId));
    }

    @Operation(summary = "완성 세션 커밋", description = "완료된 세션 전체(종목·세트)를 스냅샷으로 커밋한다.")
    @PostMapping(version = "1")
    public ResponseEntity<WorkoutHistoryDetailResponse> createWorkoutHistory(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody WorkoutHistoryCommitRequest request
    ) {
        WorkoutHistoryDetailResponse data = workoutHistoryService.createWorkoutHistory(loginUserId, request);
        return ResponseEntity.created(URI.create("/api/v1/workouts/" + data.id())).body(data);
    }

    @Operation(summary = "세션 전체 수정", description = "세션 스냅샷을 통째로 교체한다(하위 트리 전량 삭제 후 재삽입). 본인 소유만.")
    @PutMapping(path = "/{workoutHistoryId}", version = "1")
    public ResponseEntity<WorkoutHistoryDetailResponse> replaceWorkoutHistory(
            @LoginUser UUID loginUserId,
            @Parameter(description = "워크아웃 ID", required = true) @PathVariable UUID workoutHistoryId,
            @Valid @RequestBody WorkoutHistoryCommitRequest request
    ) {
        return ResponseEntity.ok(workoutHistoryService.replaceWorkoutHistory(loginUserId, workoutHistoryId, request));
    }

    @Operation(summary = "세션 삭제", description = "워크아웃과 하위 종목·세트를 삭제한다. 본인 소유만.")
    @DeleteMapping(path = "/{workoutHistoryId}", version = "1")
    public ResponseEntity<Void> deleteWorkoutHistory(
            @LoginUser UUID loginUserId,
            @Parameter(description = "워크아웃 ID", required = true) @PathVariable UUID workoutHistoryId
    ) {
        workoutHistoryService.deleteWorkoutHistory(loginUserId, workoutHistoryId);
        return ResponseEntity.noContent().build();
    }
}
