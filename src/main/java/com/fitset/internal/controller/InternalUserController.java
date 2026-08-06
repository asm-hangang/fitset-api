package com.fitset.internal.controller;

import com.fitset.common.response.ApiResponse;
import com.fitset.common.response.ListResponse;
import com.fitset.internal.dto.InternalBodyWeightResponse;
import com.fitset.internal.dto.InternalExerciseSetResponse;
import com.fitset.internal.dto.InternalUserProfileResponse;
import com.fitset.internal.dto.InternalWorkoutResponse;
import com.fitset.internal.dto.InternalWorkoutSessionResponse;
import com.fitset.internal.service.InternalUserService;
import com.fitset.internal.service.InternalWorkoutService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "내부 API", description = "AI 서버가 호출하는 서버간 조회 API (읽기 전용·버저닝 없음)")
@RestController
@RequestMapping("/internal/users/{userId}")
@RequiredArgsConstructor
public class InternalUserController {

    private final InternalUserService internalUserService;
    private final InternalWorkoutService internalWorkoutService;

    @Operation(summary = "유저 프로필 조회", description = "추천에 쓰는 신체 정보·운동 목적·수준·기피 부위를 조회한다. 체중은 최신 측정값이다.")
    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<InternalUserProfileResponse>> getProfile(
            @Parameter(description = "유저 ID", required = true) @PathVariable UUID userId) {
        return ResponseEntity.ok(ApiResponse.ok(internalUserService.getProfile(userId)));
    }

    @Operation(summary = "최근 운동 기록 조회", description = "최근 N일 세션을 종목·세트 포함 원본 그대로 최신순 반환한다. 집계는 하지 않는다.")
    @GetMapping("/workouts")
    public ResponseEntity<ApiResponse<ListResponse<InternalWorkoutResponse>>> getWorkouts(
            @Parameter(description = "유저 ID", required = true) @PathVariable UUID userId,
            @Parameter(description = "오늘부터 과거 N일 (기본 14, 최대 90)") @RequestParam(required = false)
                    Integer days) {
        return ResponseEntity.ok(
                ApiResponse.ok(ListResponse.of(internalWorkoutService.getRecentWorkouts(userId, days))));
    }

    @Operation(summary = "체중 추이 조회", description = "체중 측정 이력을 기간으로 잘라 시각 오름차순으로 반환한다.")
    @GetMapping("/body-weights")
    public ResponseEntity<ApiResponse<ListResponse<InternalBodyWeightResponse>>> getBodyWeights(
            @Parameter(description = "유저 ID", required = true) @PathVariable UUID userId,
            @Parameter(description = "조회 시작일 (기본 to−180일)") @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "조회 종료일 (기본 오늘)") @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(description = "최대 행 수 (기본 365, 최대 1000)") @RequestParam(required = false)
                    Integer limit) {
        return ResponseEntity.ok(
                ApiResponse.ok(ListResponse.of(internalUserService.getBodyWeights(userId, from, to, limit))));
    }

    @Operation(summary = "종목별 수행 세트 조회", description = "종목 1개의 수행 세트를 세션 중첩 없이 평탄하게 반환한다. PR 추이 차트용.")
    @GetMapping("/exercises/{slug}/sets")
    public ResponseEntity<ApiResponse<ListResponse<InternalExerciseSetResponse>>> getExerciseSets(
            @Parameter(description = "유저 ID", required = true) @PathVariable UUID userId,
            @Parameter(description = "종목 slug", required = true) @PathVariable String slug,
            @Parameter(description = "조회 시작일 (기본 to−180일)") @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "조회 종료일 (기본 오늘)") @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(description = "최대 행 수 (기본 500, 최대 2000)") @RequestParam(required = false)
                    Integer limit) {
        return ResponseEntity.ok(ApiResponse.ok(
                ListResponse.of(internalWorkoutService.getExerciseSets(userId, slug, from, to, limit))));
    }

    @Operation(summary = "세션 요약 목록 조회", description = "종목·세트 없이 세션 메타만 반환한다. 운동 시간·빈도 차트용.")
    @GetMapping("/workout-sessions")
    public ResponseEntity<ApiResponse<ListResponse<InternalWorkoutSessionResponse>>> getWorkoutSessions(
            @Parameter(description = "유저 ID", required = true) @PathVariable UUID userId,
            @Parameter(description = "조회 시작일 (기본 to−180일)") @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "조회 종료일 (기본 오늘)") @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(description = "최대 행 수 (기본 200, 최대 1000)") @RequestParam(required = false)
                    Integer limit) {
        return ResponseEntity.ok(ApiResponse.ok(
                ListResponse.of(internalWorkoutService.getWorkoutSessions(userId, from, to, limit))));
    }
}
