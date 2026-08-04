package com.fitset.exercise.service;

import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.dto.EquipmentResponse;
import com.fitset.exercise.repository.EquipmentRepository;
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
