package com.fitset.exercise.controller;

import com.fitset.common.dto.ListApiResponse;
import com.fitset.exercise.dto.MuscleResponse;
import com.fitset.exercise.service.MuscleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class MuscleController implements MuscleApi {

    private final MuscleService muscleService;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/muscles", version = "1")
    public ListApiResponse<MuscleResponse> getMuscles() {
        return ListApiResponse.of(muscleService.getMuscles().stream()
                .map(MuscleResponse::from)
                .toList());
    }
}
