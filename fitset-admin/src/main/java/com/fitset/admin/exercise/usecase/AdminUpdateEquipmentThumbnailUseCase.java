package com.fitset.admin.exercise.usecase;

import com.fitset.core.domain.exercise.ImageType;
import com.fitset.core.domain.exercise.equipment.EquipmentCategory;
import com.fitset.core.domain.exercise.equipment.EquipmentCategoryRepository;
import com.fitset.core.infra.media.MediaStorage;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminUpdateEquipmentThumbnailUseCase {

    private static final String DIRECTORY = "equipments";

    private final EquipmentCategoryRepository equipmentCategoryRepository;
    private final MediaStorage mediaStorage;

    public record Input(
            UUID equipmentId,
            @Nullable String contentType,
            byte[] content
    ) {
    }

    @Transactional
    public void execute(Input input) {
        EquipmentCategory equipment = equipmentCategoryRepository.getById(input.equipmentId());

        ImageType type = ImageType.fromContentType(input.contentType());
        String previousKey = equipment.getThumbnailKey();
        String thumbnailKey = mediaStorage.upload(DIRECTORY, type, input.content());
        equipment.changeThumbnail(thumbnailKey);

        equipmentCategoryRepository.save(equipment);
        mediaStorage.delete(previousKey);
    }
}
