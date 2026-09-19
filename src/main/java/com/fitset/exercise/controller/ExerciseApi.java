package com.fitset.exercise.controller;

import com.fitset.common.dto.ListApiResponse;
import com.fitset.exercise.dto.ExerciseDetailResponse;
import com.fitset.exercise.dto.ExerciseResponse;
import com.fitset.exercise.dto.SimilarExerciseResponse;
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

    @Operation(
            summary = "유사 운동 조회",
            description = "손목 움직임 패턴과 손등 방향이 같은 종목을 유사도(자세·장비·근육 겹침) 순으로 조회한다.")
    ListApiResponse<SimilarExerciseResponse> getSimilarExercises(
            @Parameter(description = "운동 종목 ID", required = true) UUID exerciseId,
            @Parameter(description = "최대 반환 개수") int limit
    );
}
