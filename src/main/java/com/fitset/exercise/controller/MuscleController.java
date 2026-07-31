package com.fitset.exercise.controller;

import com.fitset.common.response.ApiResponse;
import com.fitset.common.response.ListResponse;
import com.fitset.exercise.dto.MuscleResponse;
import com.fitset.exercise.service.MuscleQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/muscles")
@RequiredArgsConstructor
public class MuscleController {

    private final MuscleQueryService muscleQueryService;

    @GetMapping(version = "1")
    public ResponseEntity<ApiResponse<ListResponse<MuscleResponse>>> getMuscles() {
        return ResponseEntity.ok(ApiResponse.ok(muscleQueryService.getMuscles()));
    }
}
