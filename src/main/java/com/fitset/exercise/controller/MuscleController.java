package com.fitset.exercise.controller;

import com.fitset.common.dto.ListApiResponse;
import com.fitset.exercise.dto.MuscleResponse;
import com.fitset.exercise.service.MuscleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "근육", description = "근육 그룹 라이브러리 조회 API")
@RestController
@RequestMapping("/muscles")
@RequiredArgsConstructor
public class MuscleController {

    private final MuscleService muscleService;

    @Operation(summary = "근육 그룹 목록 조회", description = "근육 그룹 라이브러리 전체 목록을 조회한다.")
    @GetMapping(version = "1")
    public ResponseEntity<ListApiResponse<MuscleResponse>> getMuscles() {
        return ResponseEntity.ok(ListApiResponse.of(muscleService.getMuscles()));
    }
}
