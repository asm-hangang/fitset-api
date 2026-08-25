package com.fitset.exercise.equipment;

import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.equipment.domain.Equipment;
import com.fitset.exercise.equipment.dto.EquipmentResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EquipmentService {

    private final EquipmentReader equipmentReader;
    private final MediaUrlFactory mediaUrlFactory;

    public List<EquipmentResponse> getEquipments() {
        return equipmentReader.readAll().stream()
                .map(this::toResponse)
                .toList();
    }

    private EquipmentResponse toResponse(Equipment equipment) {
        return EquipmentResponse.from(equipment, mediaUrlFactory.url(equipment.getThumbnailKey()));
    }
}
