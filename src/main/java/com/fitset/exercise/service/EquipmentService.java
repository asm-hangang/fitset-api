package com.fitset.exercise.service;

import com.fitset.exercise.component.MediaUrlFactory;
import com.fitset.exercise.dto.EquipmentResponse;
import com.fitset.exercise.repository.EquipmentRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EquipmentService {

    private final EquipmentRepository equipmentRepository;
    private final MediaUrlFactory mediaUrlFactory;

    public List<EquipmentResponse> getEquipments() {
        return EquipmentResponse.ofAll(equipmentRepository.findAll(), mediaUrlFactory);
    }
}
