package com.fitset.workout.controller;

import com.fitset.auth.web.LoginUser;
import com.fitset.common.response.ApiResponse;
import com.fitset.common.response.ListResponse;
import com.fitset.workout.dto.WorkoutCommitRequest;
import com.fitset.workout.dto.WorkoutDetailResponse;
import com.fitset.workout.dto.WorkoutSummaryResponse;
import com.fitset.workout.service.WorkoutService;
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

@Tag(name = "워크아웃", description = "운동 세션 기록 CRUD API")
@RestController
@RequestMapping("/workouts")
@RequiredArgsConstructor
public class WorkoutController {

    private final WorkoutService workoutService;

    @Operation(summary = "세션 이력 목록 조회", description = "본인 소유 워크아웃을 최신순으로 조회한다.")
    @GetMapping(version = "1")
    public ResponseEntity<ApiResponse<ListResponse<WorkoutSummaryResponse>>> getWorkouts(
            @LoginUser UUID loginUserId) {
        return ResponseEntity.ok(ApiResponse.ok(ListResponse.of(workoutService.getWorkouts(loginUserId))));
    }

    @Operation(summary = "세션 상세 조회", description = "워크아웃 ID로 종목·세트 구성 전체를 조회한다. 본인 소유만.")
    @GetMapping(path = "/{workoutId}", version = "1")
    public ResponseEntity<ApiResponse<WorkoutDetailResponse>> getWorkout(
            @LoginUser UUID loginUserId,
            @Parameter(description = "워크아웃 ID", required = true) @PathVariable UUID workoutId) {
        return ResponseEntity.ok(ApiResponse.ok(workoutService.getWorkout(loginUserId, workoutId)));
    }

    @Operation(summary = "완성 세션 커밋", description = "완료된 세션 전체(종목·세트)를 스냅샷으로 커밋한다.")
    @PostMapping(version = "1")
    public ResponseEntity<ApiResponse<WorkoutDetailResponse>> createWorkout(
            @LoginUser UUID loginUserId, @Valid @RequestBody WorkoutCommitRequest request) {
        WorkoutDetailResponse data = workoutService.createWorkout(loginUserId, request);
        return ResponseEntity.created(URI.create("/api/v1/workouts/" + data.id())).body(ApiResponse.ok(data));
    }

    @Operation(summary = "세션 전체 수정", description = "세션 스냅샷을 통째로 교체한다(하위 트리 전량 삭제 후 재삽입). 본인 소유만.")
    @PutMapping(path = "/{workoutId}", version = "1")
    public ResponseEntity<ApiResponse<WorkoutDetailResponse>> replaceWorkout(
            @LoginUser UUID loginUserId,
            @Parameter(description = "워크아웃 ID", required = true) @PathVariable UUID workoutId,
            @Valid @RequestBody WorkoutCommitRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(workoutService.replaceWorkout(loginUserId, workoutId, request)));
    }

    @Operation(summary = "세션 삭제", description = "워크아웃과 하위 종목·세트를 삭제한다. 본인 소유만.")
    @DeleteMapping(path = "/{workoutId}", version = "1")
    public ResponseEntity<Void> deleteWorkout(
            @LoginUser UUID loginUserId,
            @Parameter(description = "워크아웃 ID", required = true) @PathVariable UUID workoutId) {
        workoutService.deleteWorkout(loginUserId, workoutId);
        return ResponseEntity.noContent().build();
    }
}
