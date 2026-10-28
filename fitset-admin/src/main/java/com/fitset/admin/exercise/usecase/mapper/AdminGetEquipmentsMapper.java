package com.fitset.admin.exercise.usecase.mapper;

import com.fitset.admin.exercise.usecase.AdminGetEquipmentsUseCase.Output;
import com.fitset.core.domain.exercise.equipment.EquipmentCategory;
import com.fitset.core.infra.media.MediaProperties;
import java.util.List;

public final class AdminGetEquipmentsMapper {

    private AdminGetEquipmentsMapper() {
    }

    public static Output toOutput(List<EquipmentCategory> equipments, MediaProperties mediaProperties) {
        return new Output(equipments.stream()
                .map(equipment -> new Output.Equipment(
                        equipment.getId(),
                        equipment.getName(),
                        equipment.getDescription(),
                        mediaProperties.url(equipment.getThumbnailKey())))
                .toList());
    }
}
