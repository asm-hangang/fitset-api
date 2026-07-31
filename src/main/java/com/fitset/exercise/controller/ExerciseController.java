package com.fitset.exercise.controller;

import com.fitset.common.response.ApiResponse;
import com.fitset.common.response.ListResponse;
import com.fitset.exercise.dto.ExerciseDetailResponse;
import com.fitset.exercise.dto.ExerciseResponse;
import com.fitset.exercise.service.ExerciseQueryService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/exercises")
@RequiredArgsConstructor
public class ExerciseController {

    private final ExerciseQueryService exerciseQueryService;

    @GetMapping(version = "1")
    public ResponseEntity<ApiResponse<ListResponse<ExerciseResponse>>> getExercises() {
        return ResponseEntity.ok(ApiResponse.ok(exerciseQueryService.getExercises()));
    }

    @GetMapping(path = "/{exerciseId}", version = "1")
    public ResponseEntity<ApiResponse<ExerciseDetailResponse>> getExercise(@PathVariable UUID exerciseId) {
        return ResponseEntity.ok(ApiResponse.ok(exerciseQueryService.getExercise(exerciseId)));
    }
}
