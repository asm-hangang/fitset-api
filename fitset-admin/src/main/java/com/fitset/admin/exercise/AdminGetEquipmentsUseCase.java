package com.fitset.admin.exercise;

import com.fitset.core.domain.exercise.equipment.EquipmentCategory;
import com.fitset.core.domain.exercise.equipment.EquipmentCategoryRepository;
import com.fitset.core.infra.media.MediaProperties;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminGetEquipmentsUseCase {

    private final EquipmentCategoryRepository equipmentCategoryRepository;
    private final MediaProperties mediaProperties;

    public record Output(
            List<Equipment> items
    ) {

        public record Equipment(
                UUID id,
                String name,
                String description,
                String thumbnailUrl
        ) {
        }
    }

    @Transactional(readOnly = true)
    public Output execute() {
        List<EquipmentCategory> equipments = equipmentCategoryRepository.findAll();

        return toOutput(equipments);
    }

    private Output toOutput(List<EquipmentCategory> equipments) {
        return new Output(equipments.stream()
                .map(equipment -> new Output.Equipment(
                        equipment.getId(),
                        equipment.getName(),
                        equipment.getDescription(),
                        mediaProperties.url(equipment.getThumbnailKey())))
                .toList());
    }
}
