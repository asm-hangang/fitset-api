package com.fitset.admin.exercise.usecase;

import com.fitset.admin.exercise.usecase.mapper.AdminGetEquipmentsMapper;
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

        return AdminGetEquipmentsMapper.toOutput(equipments, mediaProperties);
    }
}
