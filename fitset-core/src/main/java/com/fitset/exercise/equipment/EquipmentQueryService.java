package com.fitset.exercise.equipment;

import com.fitset.exercise.MediaUrlFactory;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EquipmentQueryService {

    private final EquipmentRepository equipmentRepository;
    private final MediaUrlFactory mediaUrlFactory;

    public List<EquipmentResponse> getEquipments() {
        return equipmentRepository.findAll().stream()
                .map(equipment -> EquipmentResponse.from(equipment, mediaUrlFactory))
                .toList();
    }
}
