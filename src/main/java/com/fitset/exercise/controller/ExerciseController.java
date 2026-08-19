package com.fitset.exercise.controller;

import com.fitset.common.ApiResponse;
import com.fitset.common.ListResponse;
import com.fitset.exercise.dto.ExerciseDetailResponse;
import com.fitset.exercise.dto.ExerciseResponse;
import com.fitset.exercise.dto.SimilarExerciseResponse;
import com.fitset.exercise.service.ExerciseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "운동 종목", description = "운동 종목 라이브러리 조회 API")
@RestController
@RequestMapping("/exercises")
@RequiredArgsConstructor
public class ExerciseController {

    private final ExerciseService exerciseService;

    @Operation(summary = "운동 종목 목록 조회", description = "운동 종목 라이브러리 전체 목록을 조회한다.")
    @GetMapping(version = "1")
    public ResponseEntity<ListResponse<ExerciseResponse>> getExercises() {
        return ResponseEntity.ok(ListResponse.of(exerciseService.getExercises()));
    }

    @Operation(
            summary = "운동 종목 상세 조회",
            description = "운동 종목 ID로 단건 상세(근육·장비·수행 절차 포함)를 조회한다.",
            responses = {
                @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공"),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "404", description = "존재하지 않는 종목 (EXERCISE_NOT_FOUND)")
            })
    @GetMapping(path = "/{exerciseId}", version = "1")
    public ResponseEntity<ExerciseDetailResponse> getExercise(
            @Parameter(description = "운동 종목 ID", required = true) @PathVariable UUID exerciseId
    ) {
        return ResponseEntity.ok(exerciseService.getExercise(exerciseId));
    }

    @Operation(
            summary = "유사 운동 조회",
            description = "손목 움직임 패턴과 손등 방향이 같은 종목을 유사도(자세·장비·근육 겹침) 순으로 조회한다.",
            responses = {
                @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공"),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "404", description = "존재하지 않는 종목 (EXERCISE_NOT_FOUND)")
            })
    @GetMapping(path = "/{exerciseId}/similar", version = "1")
    public ResponseEntity<ListResponse<SimilarExerciseResponse>> getSimilarExercises(
            @Parameter(description = "운동 종목 ID", required = true) @PathVariable UUID exerciseId,
            @Parameter(description = "최대 반환 개수") @RequestParam(defaultValue = "5") int limit
    ) {
        return ResponseEntity.ok(ListResponse.of(exerciseService.getSimilarExercises(exerciseId, limit)));
    }
}
