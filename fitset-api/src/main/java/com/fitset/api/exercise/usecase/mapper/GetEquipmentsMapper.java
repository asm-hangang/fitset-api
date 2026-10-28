package com.fitset.api.exercise.usecase.mapper;

import com.fitset.api.exercise.usecase.GetEquipmentsUseCase.Output;
import com.fitset.core.domain.exercise.EquipmentCategory;
import com.fitset.core.infra.media.MediaProperties;
import java.util.List;

public final class GetEquipmentsMapper {

    private GetEquipmentsMapper() {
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
