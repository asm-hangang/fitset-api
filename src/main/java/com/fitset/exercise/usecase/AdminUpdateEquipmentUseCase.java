package com.fitset.exercise.usecase;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.exercise.domain.EquipmentCategory;
import com.fitset.exercise.repository.EquipmentCategoryRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class AdminUpdateEquipmentUseCase {

    private final EquipmentCategoryRepository equipmentCategoryRepository;

    public record Input(
            UUID equipmentId,
            String name,
            String description
    ) {
    }

    public void execute(Input input) {
        EquipmentCategory equipment = equipmentCategoryRepository.findById(input.equipmentId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.EQUIPMENT_NOT_FOUND));
        equipment.update(input.name(), input.description());

        equipmentCategoryRepository.save(equipment);
    }
}
