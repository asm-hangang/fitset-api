package com.fitset.exercise.dto;

import com.fitset.exercise.domain.Equipment;
import java.util.List;

public record EquipmentListResponse(List<EquipmentResponse> equipments) {

    public static EquipmentListResponse from(List<Equipment> equipments) {
        return new EquipmentListResponse(equipments.stream().map(EquipmentResponse::from).toList());
    }
}
