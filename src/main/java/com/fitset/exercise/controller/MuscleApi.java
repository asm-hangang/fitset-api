package com.fitset.exercise.controller;

import com.fitset.common.dto.ListApiResponse;
import com.fitset.exercise.dto.MuscleResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = ExerciseApi.TAG)
public interface MuscleApi {

    @Operation(summary = "근육 그룹 목록 조회", description = "근육 그룹 라이브러리 전체 목록을 조회한다.")
    ListApiResponse<MuscleResponse> getMuscles();
}
