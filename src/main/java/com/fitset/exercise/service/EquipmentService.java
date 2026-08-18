package com.fitset.exercise.service;

import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.MediaAsset;
import com.fitset.exercise.dto.EquipmentResponse;
import com.fitset.exercise.implement.EquipmentReader;
import com.fitset.exercise.implement.MediaUrlFactory;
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
        return EquipmentResponse.from(
                equipment, mediaUrlFactory.url(MediaAsset.EQUIPMENT_THUMBNAIL, equipment.getSlug()));
    }
}
