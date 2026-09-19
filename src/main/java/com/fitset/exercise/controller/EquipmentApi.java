package com.fitset.exercise.controller;

import com.fitset.common.dto.ListApiResponse;
import com.fitset.exercise.dto.EquipmentResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = ExerciseApi.TAG)
public interface EquipmentApi {

    @Operation(summary = "운동 장비 목록 조회", description = "운동 장비 라이브러리 전체 목록을 조회한다.")
    ListApiResponse<EquipmentResponse> getEquipments();
}
