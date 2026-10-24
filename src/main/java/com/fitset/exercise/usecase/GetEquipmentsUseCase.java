package com.fitset.exercise.usecase;

import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.MediaProperties;
import com.fitset.exercise.repository.EquipmentRepository;
import com.fitset.exercise.usecase.output.EquipmentOutput;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetEquipmentsUseCase {

    private final EquipmentRepository equipmentRepository;
    private final MediaProperties mediaProperties;

    public record Output(
            List<EquipmentOutput> items
    ) {

        static Output of(List<Equipment> equipments, MediaProperties mediaProperties) {
            return new Output(equipments.stream()
                    .map(equipment -> EquipmentOutput.of(equipment, mediaProperties))
                    .toList());
        }
    }

    public Output execute() {
        return Output.of(equipmentRepository.findAll(), mediaProperties);
    }
}
