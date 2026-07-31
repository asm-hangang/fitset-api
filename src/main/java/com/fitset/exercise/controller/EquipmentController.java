package com.fitset.exercise.controller;

import com.fitset.common.response.ApiResponse;
import com.fitset.common.response.ListResponse;
import com.fitset.exercise.dto.EquipmentResponse;
import com.fitset.exercise.service.EquipmentQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/equipments")
@RequiredArgsConstructor
public class EquipmentController {

    private final EquipmentQueryService equipmentQueryService;

    @GetMapping(version = "1")
    public ResponseEntity<ApiResponse<ListResponse<EquipmentResponse>>> getEquipments() {
        return ResponseEntity.ok(ApiResponse.ok(equipmentQueryService.getEquipments()));
    }
}
