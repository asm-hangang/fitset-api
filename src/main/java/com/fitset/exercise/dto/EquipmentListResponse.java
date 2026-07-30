package com.fitset.exercise.dto;

import com.fitset.exercise.domain.Equipment;
import java.util.List;
import java.util.UUID;

public record EquipmentListResponse(List<InnerEquipmentResponse> equipments) {

    public static EquipmentListResponse from(List<Equipment> equipments) {
        return new EquipmentListResponse(equipments.stream().map(InnerEquipmentResponse::from).toList());
    }

    public record InnerEquipmentResponse(UUID id, String name, String thumbnailUrl) {

        public static InnerEquipmentResponse from(Equipment equipment) {
            return new InnerEquipmentResponse(
                    equipment.getId(), equipment.getName(), equipment.getThumbnailUrl());
        }
    }
}
