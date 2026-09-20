package com.fitset.exercise.controller;

import com.fitset._common.dto.ListApiResponse;
import com.fitset.exercise.dto.EquipmentResponse;
import com.fitset.exercise.dto.ExerciseDetailResponse;
import com.fitset.exercise.dto.ExerciseResponse;
import com.fitset.exercise.dto.MuscleResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;

@Tag(name = "종목 라이브러리", description = "운동 종목·근육·장비 라이브러리 조회 API")
public interface ExerciseApi {

    @Operation(summary = "운동 종목 목록 조회", description = "운동 종목 라이브러리 전체 목록을 조회한다.")
    ListApiResponse<ExerciseResponse> getExercises();

    @Operation(summary = "운동 종목 상세 조회", description = "운동 종목 ID로 단건 상세(근육·장비·수행 절차 포함)를 조회한다.")
    ExerciseDetailResponse getExercise(
            @Parameter(description = "운동 종목 ID", required = true) UUID exerciseId
    );

    @Operation(summary = "근육 그룹 목록 조회", description = "근육 그룹 라이브러리 전체 목록을 조회한다.")
    ListApiResponse<MuscleResponse> getMuscles();

    @Operation(summary = "운동 장비 목록 조회", description = "운동 장비 라이브러리 전체 목록을 조회한다.")
    ListApiResponse<EquipmentResponse> getEquipments();
}
