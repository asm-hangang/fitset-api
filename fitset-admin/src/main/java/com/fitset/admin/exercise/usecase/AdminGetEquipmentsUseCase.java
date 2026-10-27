package com.fitset.admin.exercise.usecase;

import com.fitset.admin.exercise.usecase.output.EquipmentOutput;
import com.fitset.core.domain.exercise.EquipmentCategory;
import com.fitset.core.domain.exercise.MediaProperties;
import com.fitset.core.domain.exercise.repository.EquipmentCategoryRepository;
import java.util.List;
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
            List<EquipmentOutput> items
    ) {

        static Output of(List<EquipmentCategory> equipments, MediaProperties mediaProperties) {
            return new Output(equipments.stream()
                    .map(equipment -> EquipmentOutput.of(equipment, mediaProperties))
                    .toList());
        }
    }

    public Output execute() {
        return Output.of(equipmentCategoryRepository.findAll(), mediaProperties);
    }
}
