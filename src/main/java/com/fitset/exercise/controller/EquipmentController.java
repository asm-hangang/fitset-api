package com.fitset.exercise.controller;

import com.fitset.common.dto.ListApiResponse;
import com.fitset.exercise.dto.EquipmentResponse;
import com.fitset.exercise.service.EquipmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class EquipmentController implements EquipmentApi {

    private final EquipmentService equipmentService;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/equipments", version = "1")
    public ListApiResponse<EquipmentResponse> getEquipments() {
        return ListApiResponse.of(equipmentService.getEquipments().stream()
                .map(EquipmentResponse::from)
                .toList());
    }
}
