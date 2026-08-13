package com.fitset.exercise.equipment;

import com.fitset.exercise.MediaUrlFactory;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import org.springframework.transaction.annotation.Transactional;

@Service
@Validated
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EquipmentQueryService {

    private final EquipmentReader equipmentReader;
    private final MediaUrlFactory mediaUrlFactory;

    public List<EquipmentResponse> getEquipments() {
        return equipmentReader.readAll().stream()
                .map(equipment -> EquipmentResponse.from(equipment, mediaUrlFactory))
                .toList();
    }
}
