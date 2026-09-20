package com.fitset.exercise.controller;

import com.fitset.common.dto.ListApiResponse;
import com.fitset.exercise.dto.ExerciseDetailResponse;
import com.fitset.exercise.dto.ExerciseResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;

@Tag(name = ExerciseApi.TAG, description = "운동 종목·근육·장비 라이브러리 조회 API")
public interface ExerciseApi {

    String TAG = "종목 라이브러리";

    @Operation(summary = "운동 종목 목록 조회", description = "운동 종목 라이브러리 전체 목록을 조회한다.")
    ListApiResponse<ExerciseResponse> getExercises();

    @Operation(summary = "운동 종목 상세 조회", description = "운동 종목 ID로 단건 상세(근육·장비·수행 절차 포함)를 조회한다.")
    ExerciseDetailResponse getExercise(
            @Parameter(description = "운동 종목 ID", required = true) UUID exerciseId
    );
}
