package com.fitset.exercise.controller;

import com.fitset.common.response.ApiResponse;
import com.fitset.common.web.InternalApi;
import com.fitset.exercise.dto.InternalExerciseResponse;
import com.fitset.exercise.service.InternalExerciseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "내부 API", description = "AI 서버가 호출하는 서버간 조회 API (읽기 전용·버저닝 없음)")
@InternalApi
@RestController
@RequestMapping("/internal/exercises")
@RequiredArgsConstructor
public class InternalExerciseController {

    private final InternalExerciseService internalExerciseService;

    @Operation(summary = "종목 정보 조회", description = "종목 마스터 단건을 slug 로 조회한다. 루틴 payload 채움·챗봇 운동 가이드용.")
    @GetMapping("/{slug}")
    public ResponseEntity<ApiResponse<InternalExerciseResponse>> getExercise(
            @Parameter(description = "종목 slug", required = true) @PathVariable String slug) {
        return ResponseEntity.ok(ApiResponse.ok(internalExerciseService.getExercise(slug)));
    }
}
