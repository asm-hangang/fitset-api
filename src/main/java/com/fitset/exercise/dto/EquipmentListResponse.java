package com.fitset.exercise.dto;

import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.domain.Equipment;
import java.util.List;
import java.util.UUID;

public record EquipmentListResponse(List<InnerEquipmentResponse> equipments) {

    public static EquipmentListResponse from(List<Equipment> equipments, MediaUrlFactory mediaUrlFactory) {
        return new EquipmentListResponse(
                equipments.stream().map(equipment -> InnerEquipmentResponse.from(equipment, mediaUrlFactory)).toList());
    }

    public record InnerEquipmentResponse(UUID id, String name, String thumbnailUrl) {

        public static InnerEquipmentResponse from(Equipment equipment, MediaUrlFactory mediaUrlFactory) {
            return new InnerEquipmentResponse(
                    equipment.getId(), equipment.getName(), mediaUrlFactory.equipmentThumbnailUrl(equipment.getSlug()));
        }
    }
}
