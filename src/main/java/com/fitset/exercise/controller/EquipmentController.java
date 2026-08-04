package com.fitset.exercise.controller;

import com.fitset.common.response.ApiResponse;
import com.fitset.common.response.ListResponse;
import com.fitset.exercise.dto.EquipmentResponse;
import com.fitset.exercise.service.EquipmentQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "운동 장비", description = "운동 장비 라이브러리 조회 API")
@RestController
@RequestMapping("/equipments")
@RequiredArgsConstructor
public class EquipmentController {

    private final EquipmentQueryService equipmentQueryService;

    @Operation(summary = "운동 장비 목록 조회", description = "운동 장비 라이브러리 전체 목록을 조회한다.")
    @GetMapping(version = "1")
    public ResponseEntity<ApiResponse<ListResponse<EquipmentResponse>>> getEquipments() {
        return ResponseEntity.ok(ApiResponse.ok(ListResponse.of(equipmentQueryService.getEquipments())));
    }
}
