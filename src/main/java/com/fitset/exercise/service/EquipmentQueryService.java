package com.fitset.exercise.service;

import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.dto.EquipmentListResponse;
import com.fitset.exercise.repository.EquipmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EquipmentQueryService {

    private final EquipmentRepository equipmentRepository;
    private final MediaUrlFactory mediaUrlFactory;

    public EquipmentListResponse getEquipments() {
        return EquipmentListResponse.from(equipmentRepository.findAll(), mediaUrlFactory);
    }
}
