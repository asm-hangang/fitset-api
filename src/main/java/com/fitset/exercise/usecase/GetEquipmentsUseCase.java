package com.fitset.exercise.usecase;

import com.fitset.exercise.domain.EquipmentCategory;
import com.fitset.exercise.domain.MediaProperties;
import com.fitset.exercise.repository.EquipmentCategoryRepository;
import com.fitset.exercise.usecase.output.EquipmentOutput;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetEquipmentsUseCase {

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
