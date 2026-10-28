package com.fitset.admin.exercise.usecase;

import com.fitset.core.infra.media.MediaProperties;
import com.fitset.core.domain.exercise.repository.EquipmentCategoryRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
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

    public Output execute() {
        return new Output(equipmentCategoryRepository.findAll().stream()
                .map(equipment -> new Output.Equipment(
                        equipment.getId(),
                        equipment.getName(),
                        equipment.getDescription(),
                        mediaProperties.url(equipment.getThumbnailKey())))
                .toList());
    }
}
