package com.fitset.admin.exercise.usecase;

import com.fitset.admin.exercise.client.MediaStorage;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.EquipmentCategory;
import com.fitset.core.domain.exercise.ImageType;
import com.fitset.core.domain.exercise.repository.EquipmentCategoryRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class AdminUpdateEquipmentThumbnailUseCase {

    private static final String DIRECTORY = "equipments";

    private final EquipmentCategoryRepository equipmentCategoryRepository;
    private final MediaStorage mediaStorage;

    public record Input(
            UUID equipmentId,
            String contentType,
            byte[] content
    ) {
    }

    public void execute(Input input) {
        EquipmentCategory equipment = equipmentCategoryRepository.findById(input.equipmentId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.EQUIPMENT_NOT_FOUND));
        ImageType type = ImageType.fromContentType(input.contentType());
        String previousKey = equipment.getThumbnailKey();
        equipment.changeThumbnail(mediaStorage.upload(DIRECTORY, type, input.content()));

        equipmentCategoryRepository.save(equipment);
        mediaStorage.delete(previousKey);
    }
}
