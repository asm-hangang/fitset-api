package com.fitset.exercise.controller;

import com.fitset.common.response.ApiResponse;
import com.fitset.exercise.dto.ExerciseListResponse;
import com.fitset.exercise.service.ExerciseQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/exercises")
@RequiredArgsConstructor
public class ExerciseController {

    private final ExerciseQueryService exerciseQueryService;

    @GetMapping(version = "1")
    public ResponseEntity<ApiResponse<ExerciseListResponse>> getExercises() {
        return ResponseEntity.ok(ApiResponse.ok(exerciseQueryService.getExercises()));
    }
}
