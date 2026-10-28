package com.fitset.admin.exercise.usecase;

import com.fitset.core.domain.exercise.equipment.EquipmentCategory;
import com.fitset.core.domain.exercise.equipment.EquipmentCategoryRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminUpdateEquipmentUseCase {

    private final EquipmentCategoryRepository equipmentCategoryRepository;

    public record Input(
            UUID equipmentId,
            String name,
            String description
    ) {
    }

    @Transactional
    public void execute(Input input) {
        EquipmentCategory equipment = equipmentCategoryRepository.getById(input.equipmentId());
        equipment.update(input.name(), input.description());

        equipmentCategoryRepository.save(equipment);
    }
}
